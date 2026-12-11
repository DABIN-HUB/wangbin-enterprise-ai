package cn.iocoder.yudao.module.enterpriseai.service.session.runtime;

import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.message.SendReqVO;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.message.RegenerateReqVO;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.message.AiSessionMessageAccepted;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.AiSessionMessageDO;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.session.AiSessionMessageMapper;
import cn.iocoder.yudao.module.enterpriseai.service.permission.AiAccessContext;
import cn.iocoder.yudao.module.enterpriseai.service.session.*;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.*;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiEvidenceService.Round;
import cn.iocoder.yudao.module.enterpriseai.service.session.orchestration.AiChatOrchestrator;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.session.AiSessionMessageStatus.*;

/** Worker admission is single-use; subscriber admission never claims or submits generation. */
@Service("enterpriseAiSessionStreamRuntime")
public class AiSessionStreamRuntime {
    @Resource private AiSessionAccess access;
    @Resource private AiSessionMessageService admission;
    @Resource private AiRoundStore store;
    @Resource private AiRoundJournal journal;
    @Resource private AiRoundModelGuard modelGuard;
    @Resource private AiHistoryAccessService history;
    @Resource private AiSessionMessageMapper messages;
    @Resource private AiChatOrchestrator orchestrator;

    private final ThreadPoolExecutor workers=pool("worker",8,32), subscribers=pool("subscriber",24,48);
    private final ScheduledThreadPoolExecutor heartbeat=new ScheduledThreadPoolExecutor(4, factory("lease"));
    { heartbeat.setRemoveOnCancelPolicy(true); }
    private static ThreadFactory factory(String type) {
        return Thread.ofPlatform().daemon().name("enterprise-ai-"+type+"-",0).factory();
    }
    private static ThreadPoolExecutor pool(String type,int size,int queue) {
        return new ThreadPoolExecutor(size,size,0,TimeUnit.SECONDS,new ArrayBlockingQueue<>(queue),factory(type));
    }
    private record Identity(Long tenant,Long user,Integer type,Long loginTenant,Long visitTenant,LocalDateTime expiry) {
        static Identity capture(AiAccessContext actor) {
            var login=SecurityFrameworkUtils.getLoginUser(); var auth=SecurityFrameworkUtils.getAuthentication();
            if(login==null || auth==null || !auth.isAuthenticated() || SecurityFrameworkUtils.skipPermissionCheck()
                    || !Objects.equals(login.getId(),actor.getUserId()) || login.getExpiresTime()!=null && !LocalDateTime.now().isBefore(login.getExpiresTime()))
                throw exception(RESOURCE_ACCESS_DENIED);
            return new Identity(actor.getTenantId(),login.getId(),login.getUserType(),login.getTenantId(),login.getVisitTenantId(),login.getExpiresTime());
        }
        void execute(Runnable task) {
            TenantUtils.execute(tenant,()->{
                var prior=SecurityContextHolder.getContext(); var context=SecurityContextHolder.createEmptyContext();
                LoginUser login=new LoginUser(); login.setId(user); login.setUserType(type); login.setTenantId(loginTenant);
                login.setVisitTenantId(visitTenant); login.setExpiresTime(expiry);
                context.setAuthentication(new UsernamePasswordAuthenticationToken(login,null,List.of()));
                SecurityContextHolder.setContext(context);
                try { task.run(); } finally { SecurityContextHolder.setContext(prior); }
            });
        }
    }
    private record Read(AiRoundJournal.Event event,int seq,boolean terminal) {}

    public SseEmitter send(SendReqVO req) {
        var actor=access.authorize(); var identity=Identity.capture(actor);
        return startOrSubscribe(actor,identity,admission.acceptSend(req));
    }
    public SseEmitter regenerate(RegenerateReqVO req) {
        var actor=access.authorize(); var identity=Identity.capture(actor);
        return startOrSubscribe(actor,identity,admission.acceptRegenerate(req));
    }
    private SseEmitter startOrSubscribe(AiAccessContext actor,Identity identity,AiSessionMessageAccepted accepted) {
        var row=store.owned(actor,accepted.messageId());
        // Only the original committed admission can launch. All other receipts subscribe only.
        if(accepted.created()) {
            try { workers.execute(()->identity.execute(()->executeRound(actor,row,identity))); }
            catch(RejectedExecutionException ex) { store.fail(row,null,"WORKER_BUSY",false); }
        }
        return subscribe(actor,identity,row.getId(),0);
    }
    public SseEmitter resume(Long id,String cursor) {
        if(cursor==null || !cursor.matches("0|[1-9][0-9]{0,3}")) throw exception(MESSAGE_CONFIG_INVALID);
        int value=Integer.parseInt(cursor); if(value>2048) throw exception(MESSAGE_CONFIG_INVALID);
        var actor=access.authorize(); var identity=Identity.capture(actor);
        var row=store.owned(actor,id);
        // Initial reject uses normal HTTP error; the subscriber rechecks independently before every event.
        read(actor,row.getId(),value);
        return subscribe(actor,identity,id,value);
    }
    public void stop(Long session,Long message) { store.stop(access.authorize(),session,message); }

    private void executeRound(AiAccessContext actor,AiSessionMessageDO row,Identity identity) {
        Round claim=null; ScheduledFuture<?> renew=null; Thread owner=Thread.currentThread();
        AtomicBoolean cancelled=new AtomicBoolean();
        var heartbeatFailure=new java.util.concurrent.atomic.AtomicReference<String>();
        try {
            claim=store.claim(actor,row); if(claim==null) { store.fail(row,null,"CLAIM_UNAVAILABLE",false); return; }
            var round=claim;
            renew=heartbeat.scheduleWithFixedDelay(()->identity.execute(()->{
                if(cancelled.get()) return;
                try { store.renew(round); } catch(RuntimeException ex) {
                    synchronized(cancelled) { if(!cancelled.get()) { heartbeatFailure.set(failureCode(ex)); cancelled.set(true); owner.interrupt(); } }
                }
            }),5,5,TimeUnit.SECONDS);
            Instant deadline=row.getRunDeadline().atZone(ZoneId.systemDefault()).toInstant();
            orchestrator.run(round,deadline,cancelled::get);
        } catch(RuntimeException ex) {
            // Clear interruption before the exact internal cleanup transaction. Never propagate raw provider errors.
            Thread.interrupted();
            try { store.fail(row,claim==null?null:claim.workerToken(),Objects.requireNonNullElse(heartbeatFailure.get(),failureCode(ex)),false); }
            catch(RuntimeException ignored) { /* Expiry job owns any still-generating row. */ }
        } finally {
            synchronized(cancelled) { cancelled.set(true); }
            if(renew!=null) renew.cancel(false);
            Thread.interrupted();
        }
    }
    private static String failureCode(RuntimeException ex) {
        if (ex instanceof cn.iocoder.yudao.framework.common.exception.ServiceException service) {
            var code = service.getCode();
            if (Objects.equals(code, RESOURCE_ACCESS_DENIED.getCode()) || Objects.equals(code, MESSAGE_ACCESS_RESTRICTED.getCode())
                    || Objects.equals(code, EVIDENCE_DEPENDENCY_INVALID.getCode()) || Objects.equals(code, SESSION_REVISION_CONFLICT.getCode())
                    || Objects.equals(code, RETRIEVAL_SCOPE_INVALID.getCode()) || Objects.equals(code, RESOURCE_NOT_AVAILABLE.getCode()))
                return "ROUND_RESTRICTED";
            if (Objects.equals(code, MODEL_CALL_FAILED.getCode())) return "MODEL_CALL_FAILED";
        }
        return "ROUND_FAILED";
    }
    private SseEmitter subscribe(AiAccessContext actor,Identity identity,Long id,int cursor) {
        var emitter=new SseEmitter(330_000L); AtomicBoolean closed=new AtomicBoolean();
        emitter.onCompletion(()->closed.set(true)); emitter.onTimeout(()->closed.set(true)); emitter.onError(ex->closed.set(true));
        try { subscribers.execute(()->identity.execute(()->deliver(actor,id,cursor,emitter,closed))); }
        catch(RejectedExecutionException ex) { throw exception(STREAM_RECOVERY_REQUIRED); }
        return emitter;
    }
    private void deliver(AiAccessContext actor,Long id,int cursor,SseEmitter emitter,AtomicBoolean closed) {
        long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(300), ping=System.nanoTime()+TimeUnit.SECONDS.toNanos(15);
        try {
            while(!closed.get() && System.nanoTime()<deadline) {
                var read=read(actor,id,cursor);
                if(read.event()!=null) {
                    emitter.send(SseEmitter.event().id(Integer.toString(read.seq())).name(read.event().event()).data(cn.iocoder.yudao.framework.common.util.json.JsonUtils.toJsonString(read.event().data()), org.springframework.http.MediaType.APPLICATION_JSON));
                    cursor=read.seq();
                    if(read.event().event().equals("done")) { emitter.complete(); return; }
                    continue;
                }
                if(read.terminal()) { emitter.complete(); return; }
                if(System.nanoTime()>=ping) { emitter.send(SseEmitter.event().name("ping").data(Map.of())); ping=System.nanoTime()+TimeUnit.SECONDS.toNanos(15); }
                Thread.sleep(250);
            }
            emitter.complete();
        } catch(InterruptedException ex) { Thread.currentThread().interrupt(); emitter.complete(); }
        catch(java.io.IOException ex) { emitter.complete(); }
        catch(RuntimeException ex) {
            try { emitter.send(SseEmitter.event().name("error").data(Map.of("code",STREAM_RECOVERY_REQUIRED.getCode(),"message",STREAM_RECOVERY_REQUIRED.getMsg()))); }
            catch(java.io.IOException | RuntimeException ignored) { /* Disconnected or unavailable subscriber. */ }
            emitter.complete();
        }
    }
    private Read read(AiAccessContext initial,Long id,int cursor) {
        try { return access.transaction(()->{
            var actor=access.refresh(initial); var hint=store.owned(actor,id);
            var sessionHint=access.owned(actor,hint.getSessionId(),false);
            var agent=access.lockAgent(actor,sessionHint.getAgentId());
            var session=access.owned(actor,hint.getSessionId(),true);
            actor=access.refresh(actor); access.recheckAgent(actor,agent);
            var row=messages.findMessage(session,id);
            if(row==null || !ASSISTANT.equals(row.getRole()) || !Objects.equals(row.getRequestId(),hint.getRequestId())
                    || !Objects.equals(row.getAgentRevision(),agent.getRevision()) || !Objects.equals(session.getAgentId(),agent.getId())
                    || cursor>row.getEventSeq() || !Boolean.TRUE.equals(row.getJournalValid())) throw exception(STREAM_RECOVERY_REQUIRED);
            modelGuard.verify(actor,agent,row);
            boolean terminal=!Objects.equals(row.getStatus(),GENERATING);
            if(!terminal && row.getWorkerToken()!=null) {
                store.check(new Round(actor,agent.getId(),session.getId(),id,row.getRequestId(),row.getAgentRevision(),row.getWorkerToken()),false,false);
            } else if(!terminal && (row.getRunDeadline()==null || !LocalDateTime.now().isBefore(row.getRunDeadline()))) throw exception(STREAM_RECOVERY_REQUIRED);
            if(terminal && !history.canReadMessage(actor,session,row)) throw exception(STREAM_RECOVERY_REQUIRED);
            if(row.getEventSeq()==0 && terminal) throw exception(STREAM_RECOVERY_REQUIRED);
            journal.verify(row);
            if(cursor==row.getEventSeq()) {
                if(terminal && cursor>0 && !journal.read(row,cursor-1).event().equals("done")) throw exception(STREAM_RECOVERY_REQUIRED);
                return new Read(null,cursor,terminal);
            }
            var event=journal.read(row,cursor);
            boolean metadata=event.event().equals("stream") || event.event().equals("stage");
            if(cursor==0 && !event.event().equals("stream")) throw exception(STREAM_RECOVERY_REQUIRED);
            if(!metadata && !history.canReadMessage(actor,session,row)) throw exception(STREAM_RECOVERY_REQUIRED);
            if(event.event().equals("refs")) event=AiRoundJournal.Event.of("refs",Map.of("sources",history.listSources(actor,id)));
            if(event.event().equals("done") && (!terminal || cursor+1!=row.getEventSeq())) throw exception(STREAM_RECOVERY_REQUIRED);
            return new Read(event,cursor+1,terminal);
        }); } catch(RuntimeException ex) { throw exception(STREAM_RECOVERY_REQUIRED); }
    }
    @PreDestroy public void close() { workers.shutdownNow(); subscribers.shutdownNow(); heartbeat.shutdownNow(); }
}
