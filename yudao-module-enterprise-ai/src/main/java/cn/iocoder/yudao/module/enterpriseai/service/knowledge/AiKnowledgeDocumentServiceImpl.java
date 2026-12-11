package cn.iocoder.yudao.module.enterpriseai.service.knowledge;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.document.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.enums.permission.AiKnowledgeActionEnum;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.*;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.*;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import cn.iocoder.yudao.module.enterpriseai.service.ragflow.RagflowConfigService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;
import java.io.IOException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ContentDisposition;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.Supplier;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskOperation.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskStatus.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.permission.AiKnowledgeActionEnum.*;

@Service("enterpriseAiKnowledgeDocumentService")
public class AiKnowledgeDocumentServiceImpl {
    @Resource private AiKnowledgeDocumentMapper documents;
    @Resource private AiKnowledgeMapper knowledge;
    @Resource private AiKnowledgeTaskMapper tasks;
    @Resource private AiRagflowConfigMapper configs;
    @Resource private AiAccessPolicyService policy;
    @Resource private RagflowConfigService configService;
    @Resource private RagflowSettings settings;
    @Resource private RagflowClient client;
    @Resource private AiKnowledgeTaskService executor;
    @Resource private RagflowDocumentUploadPolicy uploadPolicy;
    @Resource private PlatformTransactionManager transactionManager;

    record Scope(AiAccessContext actor, AiKnowledgeDO library, AiRagflowConfigDO config, boolean managed, Set<String> actions) {}
    private record Accepted(Long tenant, Long documentId, Long taskId, String name) {}

    AiAccessContext actor(String permission) {
        var actor = policy.context(); policy.requireFunction(actor, permission); return actor;
    }
    boolean function(AiAccessContext user, String permission) {
        try { policy.requireFunction(user, permission); return true; } catch (ServiceException ex) { return false; }
    }
    static boolean remote(String id) { return id != null && id.matches("[A-Za-z0-9_-]{1,128}"); }
    private boolean available(AiRagflowConfigDO config) {
        if (config == null || !Objects.equals(config.getStatus(),0) || !Boolean.TRUE.equals(config.getHasKey())
                || config.getRevision() == null || !RagflowApiVersion.VERSION.equals(config.getApiVersion())) return false;
        try { settings.requireAllowedUrl(config.getBaseUrl()); RagflowSettings.validateTimeouts(config.getConnectTimeoutMs(),config.getReadTimeoutMs()); return true; }
        catch (ServiceException ex) { return false; }
    }
    private boolean mapped(AiKnowledgeDO k, AiRagflowConfigDO config) {
        return k != null && config != null && Objects.equals(k.getRagflowConfigId(),config.getId())
                && remote(k.getRagflowDatasetId()) && remote(config.getRemoteOwnerId());
    }
    AiKnowledgeDO library(AiAccessContext actor, Long id, boolean lock) {
        var row = knowledge.selectOne(new QueryWrapper<AiKnowledgeDO>().eq("tenant_id",actor.getTenantId()).eq("id",id)
                .last(lock ? "FOR UPDATE" : ""));
        if (row == null) throw exception(RESOURCE_ACCESS_DENIED);
        return row;
    }
    QueryWrapper<AiKnowledgeDocumentDO> docQuery(AiAccessContext actor) {
        return new QueryWrapper<AiKnowledgeDocumentDO>().eq("tenant_id",actor.getTenantId());
    }
    AiKnowledgeDocumentDO hint(AiAccessContext actor, Long id) {
        // Identity lookup is only a routing hint; no data is returned until the parent ACL is checked.
        var row = documents.selectOne(docQuery(actor).select("id","knowledge_id").eq("id",id));
        if (row == null) throw exception(RESOURCE_ACCESS_DENIED);
        return row;
    }
    boolean usable(AiKnowledgeDO k, AiRagflowConfigDO c) {
        return mapped(k,c) && available(c) && "READY".equals(k.getSyncStatus());
    }
    private Scope readScope(AiAccessContext actor, Long id) {
        boolean manage = policy.canKnowledge(actor,id,DOC_MANAGE);
        boolean read = policy.canKnowledge(actor,id,READ_SOURCE);
        boolean download = function(actor,KNOWLEDGE_DOCUMENT_DOWNLOAD) && policy.canKnowledge(actor,id,DOWNLOAD);
        if (!manage && !read && !download) throw exception(RESOURCE_ACCESS_DENIED);
        var k = library(actor,id,false); var c = configs.summary(actor.getTenantId());
        if (!mapped(k,c) || "DELETING".equals(k.getSyncStatus()) || tasks.hasDeleteIntent(actor.getTenantId(),id,false)) throw exception(RESOURCE_ACCESS_DENIED);
        Set<String> actions = new LinkedHashSet<>();
        if (manage) { policy.requireManagementScope(actor,k.getOwnerDeptId(),k.getUserId()); actions.add(DOC_MANAGE.name()); }
        if (usable(k,c) && Objects.equals(k.getStatus(),0)) {
            if (read) actions.add(READ_SOURCE.name()); if (download) actions.add(DOWNLOAD.name());
        }
        if (actions.isEmpty()) throw exception(RESOURCE_ACCESS_DENIED);
        return new Scope(actor,k,c,manage,Set.copyOf(actions));
    }
    private QueryWrapper<AiKnowledgeDocumentDO> visible(Scope s) {
        var q = docQuery(s.actor()).eq("knowledge_id",s.library().getId());
        if (!s.managed()) q.eq("status",0).eq("sync_status","READY").isNotNull("ragflow_document_id")
                .apply("ragflow_document_id REGEXP '^[A-Za-z0-9_-]{1,128}$'")
                .isNull("pending_name").isNull("pending_file_type").isNull("pending_file_size").isNull("pending_mime_type");
        return q;
    }
    public PageResult<AiKnowledgeDocumentRespVO> page(AiKnowledgeDocumentPageReqVO request) {
        var actor=actor(KNOWLEDGE_DOCUMENT_QUERY); var scope=readScope(actor,request.getKnowledgeId());
        if (request.getPageNo()==null || request.getPageNo()<1 || request.getPageSize()==null || request.getPageSize()<1 || request.getPageSize()>200) throw exception(RESOURCE_NOT_AVAILABLE);
        var page=documents.selectPage(request,visible(scope).like(request.getName()!=null && !request.getName().isBlank(),"name",request.getName())
                .eq(request.getStatus()!=null,"status",request.getStatus()).eq(request.getSyncStatus()!=null,"sync_status",request.getSyncStatus())
                .eq(request.getParseStatus()!=null,"parse_status",request.getParseStatus()).orderByDesc("id"));
        return new PageResult<>(page.getList().stream().map(d->project(scope,d)).toList(),page.getTotal());
    }
    public AiKnowledgeDocumentRespVO get(Long id) {
        var actor=actor(KNOWLEDGE_DOCUMENT_QUERY); var scope=readScope(actor,hint(actor,id).getKnowledgeId());
        var row=documents.selectOne(visible(scope).eq("id",id));
        if(row==null) throw exception(RESOURCE_ACCESS_DENIED);
        return project(scope,row);
    }
    private static boolean stableParse(AiKnowledgeDocumentDO doc) {
        return doc.getParseStatus()!=null && Set.of("PENDING","SUCCESS","FAILED","CANCELLED").contains(doc.getParseStatus());
    }
    private boolean failedFile(AiKnowledgeDocumentDO doc, boolean lock, AiKnowledgeTaskOperation op) {
        if (!"FAILED".equals(doc.getSyncStatus())) return false;
        var task=tasks.documentIntent(doc.getTenantId(),doc.getKnowledgeId(),doc.getId(),doc.getRevision(),lock);
        return task!=null && task.getOperation()==op && task.getTaskStatus()==FAILED && task.getSourceTaskId()==null
                && Objects.equals(task.getRemoteDocumentId(),doc.getRagflowDocumentId());
    }
    boolean mutable(Scope s, AiKnowledgeDocumentDO doc, boolean lock) {
        return s.managed() && usable(s.library(),s.config()) && !tasks.hasActive(doc.getTenantId(),doc.getKnowledgeId(),null,lock)
                && !deleteIntent(doc,lock) && stableParse(doc) && !tasks.hasDocumentObservation(doc.getTenantId(),doc.getKnowledgeId(),doc.getId(),lock)
                && doc.getRevision()!=null && doc.getRevision()<Long.MAX_VALUE-3 && doc.getVersion()!=null && doc.getVersion()>0 && doc.getVersion()<Integer.MAX_VALUE;
    }
    private AiKnowledgeDocumentRespVO project(Scope s, AiKnowledgeDocumentDO d) {
        boolean manage=s.managed(), ready=remote(d.getRagflowDocumentId()) && "READY".equals(d.getSyncStatus()) && !deleteIntent(d,false);
        boolean mutable=manage && mutable(s,d,false), update=manage && function(s.actor(),KNOWLEDGE_DOCUMENT_UPDATE);
        boolean retry=mutable && d.getRagflowDocumentId()==null && Objects.equals(d.getVersion(),1)
                && function(s.actor(),KNOWLEDGE_DOCUMENT_UPLOAD) && failedFile(d,false,UPLOAD_DOCUMENT);
        boolean replace=mutable && update && remote(d.getRagflowDocumentId()) && (ready || failedFile(d,false,REPLACE_DOCUMENT));
        Set<String> caps=new LinkedHashSet<>(s.actions());
        if (!sourceEligible(s,d)) { caps.remove(READ_SOURCE.name()); caps.remove(DOWNLOAD.name()); }
        var parse = parseCapabilities(s,d,false);
        return new AiKnowledgeDocumentRespVO(d.getId(),d.getKnowledgeId(),d.getName(),d.getFileType(),d.getFileSize(),d.getMimeType(),
                d.getVersion(),manage?d.getRevision():null,d.getStatus(),d.getSyncStatus(),d.getParseStatus(),d.getParseProgress(),d.getChunkCount(),
                manage?d.getParseMessage():null,manage?d.getSyncError():null,manage?d.getMetadata():null,manage?d.getRagflowParserType():null,
                manage?d.getRagflowParserConfig():null,d.getCreateTime(),d.getUpdateTime(),Set.copyOf(caps),mutable&&update&&ready,replace,retry,manage,
                parse.start(),parse.stop(),parse.reprocess(),
                caps.contains(READ_SOURCE.name()) && previewType(d)!=null,caps.contains(DOWNLOAD.name()),
                manage && function(s.actor(),KNOWLEDGE_DOCUMENT_DELETE) && deleteAllowed(s,d,false),chunkEntry(s,d));
    }
    Scope writeScope(AiAccessContext actor, Long id, String permission, boolean lock) {
        // Config -> library -> document -> task. ACL is checked before file inspection, and repeated in the locked transaction.
        AiRagflowConfigDO c=lock?configs.lockConfig(actor.getTenantId()):configs.summary(actor.getTenantId());
        var k=library(actor,id,lock);
        policy.requireFunction(actor,permission); policy.requireKnowledge(actor,id,DOC_MANAGE);
        policy.requireManagementScope(actor,k.getOwnerDeptId(),k.getUserId());
        if (!usable(k,c) || !lock && tasks.hasDeleteIntent(actor.getTenantId(),id,false)) throw exception(RESOURCE_NOT_AVAILABLE);
        if(lock) configService.lockForReference(actor,c.getId(),c.getRevision());
        return new Scope(actor,k,c,true,Set.of(DOC_MANAGE.name()));
    }
    public AiKnowledgeDocumentUploadPolicyRespVO uploadPolicy(Long knowledgeId) {
        var u=policy.context(); policy.requireAnyFunction(u,KNOWLEDGE_DOCUMENT_UPLOAD,KNOWLEDGE_DOCUMENT_UPDATE);
        writeScope(u,knowledgeId,function(u,KNOWLEDGE_DOCUMENT_UPLOAD)?KNOWLEDGE_DOCUMENT_UPLOAD:KNOWLEDGE_DOCUMENT_UPDATE,false);
        return uploadPolicy.effective();
    }
    <T> T tx(Supplier<T> work) {
        if(TransactionSynchronizationManager.isActualTransactionActive()) throw exception(TASK_CONFLICT);
        try { return new TransactionTemplate(transactionManager).execute(status->work.get()); }
        catch(org.springframework.dao.DuplicateKeyException | org.springframework.dao.ConcurrencyFailureException ex) { throw exception(TASK_CONFLICT); }
    }
    private Long enqueue(Scope s,AiKnowledgeDocumentDO d,AiKnowledgeTaskOperation op,RagflowDocumentUploadPolicy.FileInfo file,boolean parse) {
        var meta=new AiKnowledgeTaskMeta(s.library().getRevision(),d.getVersion(),file==null?null:file.length(),file==null?null:file.sha256(),file==null?null:parse);
        return executor.enqueue(s.actor(),new AiKnowledgeTaskService.Request(s.library().getId(),d.getId(),s.config().getId(),s.config().getRevision(),d.getRevision(),op,UUID.randomUUID().toString(),meta));
    }
    private void requireParse(Scope s,boolean parse) {
        if (parse) {
            policy.requireFunction(s.actor(),KNOWLEDGE_DOCUMENT_PARSE);
            if (!Objects.equals(s.library().getStatus(),0)) throw exception(RESOURCE_NOT_AVAILABLE);
        }
    }
    void requireIdle(Scope s) { if(tasks.hasDeleteIntent(s.actor().getTenantId(),s.library().getId(),true) || tasks.hasActive(s.actor().getTenantId(),s.library().getId(),null,true)) throw exception(TASK_CONFLICT); }
    private static void initialFile(AiKnowledgeDocumentDO d,RagflowDocumentUploadPolicy.FileInfo f) {
        d.setName(f.name()); d.setFileType(f.extension()); d.setFileSize(f.length()); d.setMimeType(f.mimeType());
    }
    private static String safeResultName(MultipartFile f) { if(f==null || f.getOriginalFilename()==null) return ""; String n=f.getOriginalFilename(); return n.length()<=255 && n.codePoints().noneMatch(Character::isISOControl) && !n.contains("/") && !n.contains("\\") ? n : ""; }
    private AiKnowledgeDocumentUploadRespVO reject(MultipartFile f,ServiceException ex) { return new AiKnowledgeDocumentUploadRespVO(safeResultName(f),null,null,FAILED,ex.getMessage()); }
    public List<AiKnowledgeDocumentUploadRespVO> upload(Long knowledgeId,List<MultipartFile> files,boolean parse) {
        var initial=actor(KNOWLEDGE_DOCUMENT_UPLOAD); requireParse(writeScope(initial,knowledgeId,KNOWLEDGE_DOCUMENT_UPLOAD,false),parse);
        uploadPolicy.validateBatch(files);
        List<AiKnowledgeDocumentUploadRespVO> results=new ArrayList<>();
        for(MultipartFile file:files) {
            try {
                // Check the parent's current authorization before touching each file.
                requireParse(writeScope(actor(KNOWLEDGE_DOCUMENT_UPLOAD),knowledgeId,KNOWLEDGE_DOCUMENT_UPLOAD,false),parse);
                var info=uploadPolicy.inspect(file);
                Accepted accepted=tx(()->{
                    var s=writeScope(actor(KNOWLEDGE_DOCUMENT_UPLOAD),knowledgeId,KNOWLEDGE_DOCUMENT_UPLOAD,true);
                    requireParse(s,parse);
                    var d=new AiKnowledgeDocumentDO(); d.setTenantId(s.actor().getTenantId()); d.setKnowledgeId(knowledgeId);
                    d.setUploaderId(s.actor().getUserId()); d.setCreator(s.actor().getUserId().toString()); initialFile(d,info);
                    d.setVersion(1); d.setRevision(0L); d.setStatus(0); d.setSyncStatus("PENDING"); d.setParseStatus("PENDING");
                    d.setParseProgress(BigDecimal.ZERO); d.setChunkCount(0); d.setMetadata(Map.of());
                    if(documents.insert(d)!=1) throw exception(TASK_CONFLICT);
                    requireIdle(s);
                    return new Accepted(d.getTenantId(),d.getId(),enqueue(s,d,UPLOAD_DOCUMENT,info,parse),info.name());
                });
                results.add(dispatchFile(accepted,file,info));
            } catch(ServiceException ex) { results.add(reject(file,ex)); }
            catch(RuntimeException ex) { results.add(new AiKnowledgeDocumentUploadRespVO(safeResultName(file),null,null,UNKNOWN,"操作结果未确认，请刷新后核对")); }
        }
        return List.copyOf(results);
    }
    AiKnowledgeDocumentDO lockedDoc(Scope s,Long id) {
        var row=documents.selectOne(docQuery(s.actor()).eq("knowledge_id",s.library().getId()).eq("id",id).last("FOR UPDATE"));
        if(row==null) throw exception(RESOURCE_ACCESS_DENIED); return row;
    }
    void guardRevision(AiKnowledgeDocumentDO d,Long revision) { if(!Objects.equals(d.getRevision(),revision)) throw exception(TASK_CONFLICT); }
    UpdateWrapper<AiKnowledgeDocumentDO> guard(AiKnowledgeDocumentDO d) {
        return new UpdateWrapper<AiKnowledgeDocumentDO>().eq("tenant_id",d.getTenantId()).eq("knowledge_id",d.getKnowledgeId()).eq("id",d.getId()).eq("revision",d.getRevision());
    }
    void save(AiKnowledgeDocumentDO d,UpdateWrapper<AiKnowledgeDocumentDO> changes) { if(documents.update(null,changes)!=1) throw exception(TASK_CONFLICT); }
    private boolean replaceAllowed(Scope s,AiKnowledgeDocumentDO d,boolean lock) {
        if(!mutable(s,d,lock)) return false;
        if(d.getRagflowDocumentId()==null) return Objects.equals(d.getVersion(),1) && failedFile(d,lock,UPLOAD_DOCUMENT);
        return remote(d.getRagflowDocumentId()) && ("READY".equals(d.getSyncStatus()) || failedFile(d,lock,REPLACE_DOCUMENT));
    }
    public AiKnowledgeDocumentUploadRespVO replace(Long id,MultipartFile file,Long revision,boolean parse) {
        var u=policy.context(); policy.requireAnyFunction(u,KNOWLEDGE_DOCUMENT_UPLOAD,KNOWLEDGE_DOCUMENT_UPDATE);
        var h=hint(u,id); policy.requireKnowledge(u,h.getKnowledgeId(),DOC_MANAGE);
        var d=documents.selectOne(docQuery(u).eq("id",id).eq("knowledge_id",h.getKnowledgeId()));
        if(d==null) throw exception(RESOURCE_ACCESS_DENIED);
        String permission=d.getRagflowDocumentId()==null?KNOWLEDGE_DOCUMENT_UPLOAD:KNOWLEDGE_DOCUMENT_UPDATE;
        var scope=writeScope(u,h.getKnowledgeId(),permission,false); requireParse(scope,parse); guardRevision(d,revision);
        if(!replaceAllowed(scope,d,false) || parse && !Objects.equals(d.getStatus(),0)) throw exception(TASK_CONFLICT);
        try {
            uploadPolicy.validateBatch(List.of(file)); var info=uploadPolicy.inspect(file);
            Accepted accepted=tx(()->{
                var s=writeScope(actor(permission),h.getKnowledgeId(),permission,true); requireParse(s,parse);
                var row=lockedDoc(s,id); guardRevision(row,revision); requireIdle(s);
                boolean unbound=row.getRagflowDocumentId()==null;
                if(!Objects.equals(permission,unbound?KNOWLEDGE_DOCUMENT_UPLOAD:KNOWLEDGE_DOCUMENT_UPDATE) || !replaceAllowed(s,row,true)
                        || parse && !Objects.equals(row.getStatus(),0)) throw exception(TASK_CONFLICT);
                long next=Math.incrementExact(row.getRevision());
                var q=guard(row).set("revision",next).set("sync_status","PENDING").set("sync_error",null)
                        .set("parse_status","PENDING").set("parse_message",null).set("parse_progress",BigDecimal.ZERO).set("chunk_count",0);
                if(unbound) q.set("name",info.name()).set("file_type",info.extension()).set("file_size",info.length()).set("mime_type",info.mimeType());
                else q.set("pending_name",info.name()).set("pending_file_type",info.extension()).set("pending_file_size",info.length()).set("pending_mime_type",info.mimeType());
                save(row,q); row.setRevision(next);
                return new Accepted(row.getTenantId(),id,enqueue(s,row,unbound?UPLOAD_DOCUMENT:REPLACE_DOCUMENT,info,parse),info.name());
            });
            return dispatchFile(accepted,file,info);
        } catch(ServiceException ex) { return reject(file,ex); }
        catch(RuntimeException ex) { return new AiKnowledgeDocumentUploadRespVO(safeResultName(file),id,null,UNKNOWN,"操作结果未确认，请刷新后核对"); }
    }
    private AiKnowledgeDocumentUploadRespVO dispatchFile(Accepted a,MultipartFile file,RagflowDocumentUploadPolicy.FileInfo info) {
        // No remote call until the intent commits. Any dispatch exception is classified from durable state, not guessed as failure.
        try(InputStream input=file.getInputStream()) { executor.dispatch(a.taskId(),new AiKnowledgeTaskService.Upload(input,info.length(),info.sha256())); }
        catch(Exception ex) { /* Accepted task remains recoverable; file tasks never automatically resend. */ }
        try {
            var task=tasks.find(a.tenant(),a.taskId());
            for(int stage=0; task!=null && task.getTaskStatus()==SUCCESS && stage<3; stage++) {
                var next=tasks.continuation(a.tenant(),task.getId()); if(next==null) break;
                task=next;
                if(task.getTaskStatus()==PENDING) { try { executor.dispatch(task.getId(),null); } catch(RuntimeException ex) { /* worker owns durable recovery */ } }
                task=tasks.find(a.tenant(),task.getId());
            }
            return task==null?new AiKnowledgeDocumentUploadRespVO(a.name(),a.documentId(),a.taskId(),UNKNOWN,"任务状态未确认，请刷新后核对")
                    :new AiKnowledgeDocumentUploadRespVO(a.name(),a.documentId(),task.getId(),task.getTaskStatus(),task.getErrorMessage());
        } catch(RuntimeException ex) { return new AiKnowledgeDocumentUploadRespVO(a.name(),a.documentId(),a.taskId(),UNKNOWN,"任务状态未确认，请刷新后核对"); }
    }
    private record ParseCapabilities(boolean start, boolean stop, boolean reprocess) {}
    private record ParseTarget(Long knowledgeId, Long knowledgeRevision, Long configId, Long configRevision,
                               AiKnowledgeDocumentDO document) {}
    private record ParseAccepted(Long tenant, Long id, Long taskId, boolean locallyCancelled) {}

    private AiKnowledgeTaskDO parseIntent(Scope s, AiKnowledgeDocumentDO d, boolean lock) {
        var t = tasks.documentIntent(d.getTenantId(), d.getKnowledgeId(), d.getId(), d.getRevision(), lock);
        if (t == null || (t.getOperation() != START_PARSE && t.getOperation() != REPARSE_DOCUMENT)
                || t.getRequestMeta() == null || !Objects.equals(t.getRequestMeta().documentVersion(), d.getVersion())
                || !Objects.equals(t.getRequestMeta().knowledgeRevision(), s.library().getRevision())
                || !Objects.equals(t.getConfigId(), s.config().getId()) || !Objects.equals(t.getConfigRevision(), s.config().getRevision())
                || !Objects.equals(t.getRemoteDatasetId(), s.library().getRagflowDatasetId())
                || !Objects.equals(t.getRemoteDocumentId(), d.getRagflowDocumentId())) return null;
        // Auto-parse can be cancelled only after its file/config predecessor really committed.
        if (t.getSourceTaskId() != null) {
            var prior = tasks.find(t.getTenantId(),t.getSourceTaskId());
            if (t.getOperation() != START_PARSE || prior == null || prior.getTaskStatus() != SUCCESS
                    || (prior.getOperation() != UPLOAD_DOCUMENT && prior.getOperation() != UPDATE_DOCUMENT)
                    || prior.getRequestMeta() == null || !Boolean.TRUE.equals(prior.getRequestMeta().autoParse())
                    || !Objects.equals(prior.getKnowledgeId(),t.getKnowledgeId()) || !Objects.equals(prior.getDocumentId(),t.getDocumentId())
                    || !Objects.equals(prior.getConfigId(),t.getConfigId()) || !Objects.equals(prior.getConfigRevision(),t.getConfigRevision())
                    || !Objects.equals(prior.getRemoteDatasetId(),t.getRemoteDatasetId())
                    || !Objects.equals(prior.getRequestMeta().knowledgeRevision(),t.getRequestMeta().knowledgeRevision())
                    || !Objects.equals(prior.getRequestMeta().documentVersion(),d.getVersion())
                    || prior.getTargetRevision() == null || prior.getTargetRevision() != t.getTargetRevision()-1
                    || !Objects.equals(prior.getOperation() == UPLOAD_DOCUMENT ? prior.getResultDocumentId() : prior.getRemoteDocumentId(),t.getRemoteDocumentId())) return null;
        }
        return t;
    }

    /** A stable parse candidate still needs its current durable mapping/config-write evidence.
     * Library/config revisions may legitimately advance after a completed document command. */
    boolean stableParseIntent(Scope s,AiKnowledgeDocumentDO d,boolean lock) {
        var t = tasks.documentIntent(d.getTenantId(),d.getKnowledgeId(),d.getId(),d.getRevision(),lock);
        if (t == null || t.getRequestMeta() == null || t.getRequestMeta().documentVersion()==null || t.getOperation() == null
                || !Objects.equals(t.getConfigId(),s.config().getId()) || !Objects.equals(t.getRemoteDatasetId(),s.library().getRagflowDatasetId())
                || !Objects.equals(t.getOperation().chunk() && t.getTaskStatus()==SUCCESS ? Math.incrementExact(t.getRequestMeta().documentVersion()) : t.getRequestMeta().documentVersion(),d.getVersion())) return false;
        if (t.getOperation() == UPLOAD_DOCUMENT) return t.getTaskStatus() == SUCCESS
                && "PENDING".equals(d.getParseStatus()) && Objects.equals(t.getResultDocumentId(),d.getRagflowDocumentId());
        if (!Objects.equals(t.getRemoteDocumentId(),d.getRagflowDocumentId())) return false;
        if (t.getOperation() == UPDATE_DOCUMENT) return t.getTaskStatus() == SUCCESS;
        if(t.getOperation().chunk()) return t.getTaskStatus()==SUCCESS && !Boolean.TRUE.equals(t.getChunkCountPending())
                && t.getNextRunTime()==null && t.getLeaseToken()==null;
        return t.getOperation().parse() && (t.getTaskStatus() == SUCCESS && t.getNextRunTime() == null && t.getLeaseToken() == null
                && Set.of("SUCCESS","FAILED","CANCELLED").contains(d.getParseStatus())
                || t.getTaskStatus() == CANCELLED && "CANCELLED".equals(d.getParseStatus()));
    }

    private boolean pendingParse(AiKnowledgeTaskDO t, AiKnowledgeDocumentDO d) {
        return t != null && t.getTaskStatus() == PENDING && t.getLeaseToken() == null && t.getLeaseUntil() == null
                && "PENDING".equals(d.getSyncStatus()) && Set.of("QUEUED", "PENDING").contains(d.getParseStatus());
    }

    private ParseCapabilities parseCapabilities(Scope s, AiKnowledgeDocumentDO d, boolean lock) {
        if (!s.managed() || !function(s.actor(), KNOWLEDGE_DOCUMENT_PARSE) || !usable(s.library(), s.config())
                || !remote(d.getRagflowDocumentId()) || d.getRevision() == null || d.getRevision() < 0
                || d.getRevision() == Long.MAX_VALUE || d.getVersion() == null || d.getVersion() <= 0
                || d.getParseStatus() == null || deleteIntent(d,lock) || tasks.hasDeleteIntent(d.getTenantId(), d.getKnowledgeId(), lock)) {
            return new ParseCapabilities(false,false,false);
        }
        boolean ready = "READY".equals(d.getSyncStatus());
        boolean enabled = Objects.equals(s.library().getStatus(),0) && Objects.equals(d.getStatus(),0);
        boolean writeIdle = !tasks.hasActive(d.getTenantId(), d.getKnowledgeId(), null, lock);
        boolean stable = ready && enabled && writeIdle && stableParse(d)
                && !tasks.hasDocumentObservation(d.getTenantId(), d.getKnowledgeId(), d.getId(), lock)
                && stableParseIntent(s,d,lock);
        boolean stop = false;
        if (Set.of("PENDING", "QUEUED", "RUNNING", "UNKNOWN").contains(d.getParseStatus())) {
            var intent = parseIntent(s,d,lock);
            if (intent != null) {
                stop = pendingParse(intent,d) && !tasks.hasActive(d.getTenantId(),d.getKnowledgeId(),intent.getId(),lock)
                        || ready && writeIdle && intent.getTaskStatus() == SUCCESS
                        && Set.of("QUEUED", "RUNNING", "UNKNOWN", "PENDING").contains(d.getParseStatus());
            }
        }
        return new ParseCapabilities(stable && "PENDING".equals(d.getParseStatus()), stop,
                stable && d.getVersion() < Integer.MAX_VALUE && Set.of("SUCCESS","FAILED","CANCELLED").contains(d.getParseStatus()));
    }

    private static boolean allowed(ParseCapabilities c, AiKnowledgeTaskOperation op) {
        return switch(op) { case START_PARSE -> c.start(); case STOP_PARSE -> c.stop(); case REPARSE_DOCUMENT -> c.reprocess(); default -> false; };
    }

    private static void validateIds(List<Long> ids, int limit) {
        if (ids == null || ids.isEmpty() || ids.size() > limit || ids.stream().anyMatch(id -> id == null || id <= 0)
                || new HashSet<>(ids).size() != ids.size()) throw exception(RESOURCE_NOT_AVAILABLE);
    }

    private Long sameLibrary(AiAccessContext user, List<Long> ids) {
        var hints = documents.selectList(docQuery(user).select("id","knowledge_id").in("id",ids));
        if (hints.size() != ids.size() || hints.isEmpty()) throw exception(RESOURCE_ACCESS_DENIED);
        Long parent = hints.getFirst().getKnowledgeId();
        if (parent == null || hints.stream().anyMatch(h -> !Objects.equals(parent,h.getKnowledgeId()))) throw exception(RESOURCE_ACCESS_DENIED);
        return parent;
    }

    private List<AiKnowledgeDocumentDO> selected(Scope s, List<Long> ids) {
        var rows = documents.selectList(visible(s).in("id",ids));
        Map<Long,AiKnowledgeDocumentDO> byId = new HashMap<>();
        rows.forEach(row -> byId.put(row.getId(),row));
        if (byId.size() != ids.size() || !byId.keySet().containsAll(ids)) throw exception(RESOURCE_ACCESS_DENIED);
        return ids.stream().map(byId::get).toList();
    }

    public List<AiKnowledgeDocumentProcessRespVO> processList(String csv) {
        if (csv == null || csv.length() > 4000) throw exception(RESOURCE_NOT_AVAILABLE);
        String[] tokens = csv.split(",",201);
        if (tokens.length > 200 || Arrays.stream(tokens).anyMatch(token -> !token.matches("[1-9][0-9]{0,18}")))
            throw exception(RESOURCE_NOT_AVAILABLE);
        List<Long> ids;
        try { ids = Arrays.stream(tokens).map(Long::valueOf).toList(); }
        catch (NumberFormatException ex) { throw exception(RESOURCE_NOT_AVAILABLE); }
        validateIds(ids,200);
        var user = actor(KNOWLEDGE_DOCUMENT_QUERY);
        var scope = readScope(user,sameLibrary(user,ids));
        return selected(scope,ids).stream().map(d -> {
            var c = parseCapabilities(scope,d,false);
            return new AiKnowledgeDocumentProcessRespVO(d.getId(),d.getKnowledgeId(),d.getVersion(),scope.managed()?d.getRevision():null,
                    d.getStatus(),d.getSyncStatus(),d.getParseStatus(),d.getParseProgress(),scope.managed()?d.getParseMessage():null,
                    scope.managed()?d.getSyncError():null,d.getChunkCount(),d.getUpdateTime(),c.start(),c.stop(),c.reprocess(),
                    sourceEligible(scope,d) && scope.actions().contains(READ_SOURCE.name()) && previewType(d)!=null,
                    sourceEligible(scope,d) && scope.actions().contains(DOWNLOAD.name()),scope.managed() && function(scope.actor(),KNOWLEDGE_DOCUMENT_DELETE) && deleteAllowed(scope,d,false),chunkEntry(scope,d));
        }).toList();
    }

    public List<AiKnowledgeDocumentParseRespVO> parse(List<Long> ids) { return parseBatch(ids,START_PARSE); }
    public List<AiKnowledgeDocumentParseRespVO> cancelParse(List<Long> ids) { return parseBatch(ids,STOP_PARSE); }
    public List<AiKnowledgeDocumentParseRespVO> reprocess(List<Long> ids) { return parseBatch(ids,REPARSE_DOCUMENT); }

    private List<AiKnowledgeDocumentParseRespVO> parseBatch(List<Long> ids, AiKnowledgeTaskOperation op) {
        validateIds(ids,20);
        var user = actor(KNOWLEDGE_DOCUMENT_PARSE);
        var scope = writeScope(user,sameLibrary(user,ids),KNOWLEDGE_DOCUMENT_PARSE,false);
        // Entire initial batch is authorized and eligible before any mutation; retain exact target snapshots.
        List<ParseTarget> targets = selected(scope,ids).stream().map(d -> {
            if (!allowed(parseCapabilities(scope,d,false),op)) throw exception(TASK_CONFLICT);
            return new ParseTarget(scope.library().getId(),scope.library().getRevision(),scope.config().getId(),scope.config().getRevision(),d);
        }).toList();
        List<AiKnowledgeDocumentParseRespVO> results = new ArrayList<>();
        for (var target : targets) {
            Long id = target.document().getId();
            ParseAccepted accepted;
            try { accepted = tx(() -> acceptParse(target,op)); }
            catch (ServiceException ex) { results.add(new AiKnowledgeDocumentParseRespVO(id,null,FAILED,ex.getMessage())); continue; }
            catch (RuntimeException ex) { results.add(new AiKnowledgeDocumentParseRespVO(id,null,UNKNOWN,"操作结果未确认，请刷新后核对")); continue; }
            if (!accepted.locallyCancelled()) {
                try { executor.dispatch(accepted.taskId(),null); } catch (RuntimeException ex) { /* durable state is authoritative */ }
            }
            try {
                var task = tasks.find(accepted.tenant(),accepted.taskId());
                results.add(task == null ? new AiKnowledgeDocumentParseRespVO(id,accepted.taskId(),UNKNOWN,"任务状态未确认，请刷新后核对")
                        : new AiKnowledgeDocumentParseRespVO(id,task.getId(),task.getTaskStatus(),task.getErrorMessage()));
            } catch (RuntimeException ex) { results.add(new AiKnowledgeDocumentParseRespVO(id,accepted.taskId(),UNKNOWN,"任务状态未确认，请刷新后核对")); }
        }
        return List.copyOf(results);
    }

    private ParseAccepted acceptParse(ParseTarget target, AiKnowledgeTaskOperation op) {
        var s = writeScope(actor(KNOWLEDGE_DOCUMENT_PARSE),target.knowledgeId(),KNOWLEDGE_DOCUMENT_PARSE,true);
        var d = lockedDoc(s,target.document().getId());
        guardRevision(d,target.document().getRevision());
        if (!Objects.equals(s.library().getRevision(),target.knowledgeRevision()) || !Objects.equals(s.config().getId(),target.configId())
                || !Objects.equals(s.config().getRevision(),target.configRevision()) || !Objects.equals(d.getVersion(),target.document().getVersion())
                || !Objects.equals(d.getRagflowDocumentId(),target.document().getRagflowDocumentId())
                || !Objects.equals(d.getStatus(),target.document().getStatus())
                || !Objects.equals(d.getSyncStatus(),target.document().getSyncStatus())
                || !Objects.equals(d.getParseStatus(),target.document().getParseStatus())
                || !allowed(parseCapabilities(s,d,true),op)) throw exception(TASK_CONFLICT);
        AiKnowledgeTaskDO prior = null;
        if (op == STOP_PARSE) {
            prior = parseIntent(s,d,true);
            if (prior == null) throw exception(TASK_CONFLICT);
            var q = new UpdateWrapper<AiKnowledgeTaskDO>().eq("tenant_id",d.getTenantId()).eq("id",prior.getId())
                    .eq("target_revision",d.getRevision()).eq("task_status",prior.getTaskStatus().name());
            if (pendingParse(prior,d)) {
                // The task never claimed a write lease. No remote request and no new parse version.
                if (tasks.update(null,q.isNull("lease_token").isNull("lease_until").set("task_status",CANCELLED.name())
                        .set("next_run_time",null).set("finish_time",java.time.LocalDateTime.now()).set("error_code",null).set("error_message",null)) != 1)
                    throw exception(TASK_CONFLICT);
                save(d,guard(d).set("sync_status","READY").set("sync_error",null).set("parse_status","CANCELLED")
                        .set("parse_message",null).set("parse_progress",BigDecimal.ZERO).set("chunk_count",0));
                return new ParseAccepted(d.getTenantId(),d.getId(),prior.getId(),true);
            }
            if (prior.getTaskStatus() != SUCCESS || tasks.update(null,q.set("next_run_time",null).set("lease_token",null)
                    .set("lease_until",null).set("error_code","OBSERVATION_SUPERSEDED").set("error_message","已由停止解析任务取代")) != 1)
                throw exception(TASK_CONFLICT);
        }
        requireIdle(s);
        long revision = Math.incrementExact(d.getRevision());
        var q = guard(d).set("revision",revision).set("sync_status","PENDING").set("sync_error",null)
                .set("parse_status","QUEUED").set("parse_message",null);
        if (op != STOP_PARSE) q.set("parse_progress",BigDecimal.ZERO).set("chunk_count",0);
        if (op == REPARSE_DOCUMENT) { d.setVersion(Math.incrementExact(d.getVersion())); q.set("version",d.getVersion()); }
        save(d,q); d.setRevision(revision);
        Long taskId = enqueue(s,d,op,null,false);
        if (prior != null && Boolean.TRUE.equals(prior.getParseRunProven())) {
            if (tasks.update(null,new UpdateWrapper<AiKnowledgeTaskDO>().eq("tenant_id",d.getTenantId()).eq("id",taskId)
                    .eq("task_status",PENDING.name()).set("parse_run_proven",true)) != 1) throw exception(TASK_CONFLICT);
        }
        return new ParseAccepted(d.getTenantId(),d.getId(),taskId,false);
    }

    private static Map<String,Object> metadata(Map<String,Object> fields) {
        if(fields==null || fields.size()>100) throw exception(DOCUMENT_CONFIG_INVALID);
        Map<String,Object> normalized=new LinkedHashMap<>();
        fields.forEach((k,v)->{
            if(k==null || k.isBlank() || k.length()>128 || k.codePoints().anyMatch(Character::isISOControl)) throw exception(DOCUMENT_CONFIG_INVALID);
            if(v instanceof Double n) { if(!Double.isFinite(n)) throw exception(DOCUMENT_CONFIG_INVALID); v=BigDecimal.valueOf(n); }
            if(v instanceof BigDecimal n && (n.precision()>64 || Math.abs((long)n.scale())>64)) throw exception(DOCUMENT_CONFIG_INVALID);
            normalized.put(k,v);
        });
        try { return RagflowHttpClient.metadata(normalized); } catch(RagflowClientException ex) { throw exception(DOCUMENT_CONFIG_INVALID); }
    }
    boolean deleteIntent(AiKnowledgeDocumentDO d,boolean lock) {
        return tasks.selectOne(tasks.tenant(d.getTenantId()).select("id").eq("knowledge_id",d.getKnowledgeId()).eq("document_id",d.getId())
                .eq("operation",DELETE_DOCUMENT.name()).last(lock?"LIMIT 1 FOR UPDATE":"LIMIT 1"))!=null;
    }
    private boolean neverUploaded(Scope s,AiKnowledgeDocumentDO d,boolean lock) {
        if(d.getRagflowDocumentId()!=null || !Objects.equals(d.getVersion(),1) || !"FAILED".equals(d.getSyncStatus())
                || tasks.deletedDocumentHistory(d.getTenantId(),d.getKnowledgeId(),d.getId(),lock)!=null) return false;
        var history=tasks.selectList(tasks.tenant(d.getTenantId()).eq("knowledge_id",d.getKnowledgeId()).eq("document_id",d.getId()).last(lock?"FOR UPDATE":""));
        return !history.isEmpty() && history.stream().allMatch(t->t.getOperation()==UPLOAD_DOCUMENT && t.getTaskStatus()==FAILED
                && t.getRemoteDocumentId()==null && t.getResultDocumentId()==null && t.getSourceTaskId()==null && t.getFinishTime()!=null
                && t.getLeaseToken()==null && t.getLeaseUntil()==null && t.getNextRunTime()==null
                && Objects.equals(t.getConfigId(),s.config().getId()) && Objects.equals(t.getRemoteDatasetId(),s.library().getRagflowDatasetId())
                && t.getErrorCode()!=null && Set.of("FILE_REQUIRED","ACTOR_OR_CONFIG_UNAVAILABLE","HANDLER_UNAVAILABLE","INVALID_REQUEST","BUSINESS_REJECTED","LEASE_BUDGET_LOST").contains(t.getErrorCode()));
    }
    private boolean deleteAllowed(Scope s,AiKnowledgeDocumentDO d,boolean lock) {
        return mutable(s,d,lock) && noStagedFile(d) && (remote(d.getRagflowDocumentId()) && "READY".equals(d.getSyncStatus()) && stableParseIntent(s,d,lock) || neverUploaded(s,d,lock));
    }
    public AiKnowledgeDocumentParseRespVO delete(Long id,Long revision) {
        var u=actor(KNOWLEDGE_DOCUMENT_DELETE); var h=hint(u,id);
        Long taskId=tx(()->{
            var s=writeScope(actor(KNOWLEDGE_DOCUMENT_DELETE),h.getKnowledgeId(),KNOWLEDGE_DOCUMENT_DELETE,true);
            var d=lockedDoc(s,id); guardRevision(d,revision); requireIdle(s);
            if(!deleteAllowed(s,d,true)) throw exception(TASK_CONFLICT);
            if(d.getRagflowDocumentId()==null) {
                if(documents.delete(new QueryWrapper<AiKnowledgeDocumentDO>().eq("tenant_id",d.getTenantId()).eq("knowledge_id",d.getKnowledgeId()).eq("id",id).eq("revision",revision))!=1) throw exception(TASK_CONFLICT);
                return null;
            }
            long next=Math.incrementExact(revision);
            save(d,guard(d).set("status",1).set("sync_status","DELETING").set("sync_error",null).set("revision",next));
            d.setRevision(next);
            return enqueue(s,d,DELETE_DOCUMENT,null,false);
        });
        if(taskId==null) return new AiKnowledgeDocumentParseRespVO(id,null,SUCCESS,null);
        try { executor.dispatch(taskId,null); } catch(RuntimeException ex) { /* durable task remains authoritative */ }
        var result=tasks.find(u.getTenantId(),taskId);
        return new AiKnowledgeDocumentParseRespVO(id,taskId,result==null?UNKNOWN:result.getTaskStatus(),result==null?"操作结果未确认，请刷新后核对":result.getErrorMessage());
    }
    private static final Map<String,String> PREVIEW_TYPES=Map.ofEntries(
            Map.entry("pdf","application/pdf"),Map.entry("docx","application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            Map.entry("xlsx","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),Map.entry("pptx","application/vnd.openxmlformats-officedocument.presentationml.presentation"),
            Map.entry("txt","text/plain;charset=UTF-8"),Map.entry("md","text/plain;charset=UTF-8"),Map.entry("csv","text/plain;charset=UTF-8"),
            Map.entry("png","image/png"),Map.entry("jpg","image/jpeg"),Map.entry("jpeg","image/jpeg"),Map.entry("gif","image/gif"),Map.entry("webp","image/webp"),Map.entry("bmp","image/bmp"));
    private String previewType(AiKnowledgeDocumentDO d) {
        return d.getFileType()!=null && uploadPolicy.effective().extensions().contains(d.getFileType())?PREVIEW_TYPES.get(d.getFileType()):null;
    }
    static boolean noStagedFile(AiKnowledgeDocumentDO d) {
        return d.getPendingName()==null && d.getPendingFileType()==null && d.getPendingFileSize()==null && d.getPendingMimeType()==null;
    }
    boolean sourceEligible(Scope s,AiKnowledgeDocumentDO d) {
        return usable(s.library(),s.config()) && Objects.equals(s.library().getStatus(),0) && Objects.equals(d.getStatus(),0)
                && remote(d.getRagflowDocumentId()) && "READY".equals(d.getSyncStatus()) && noStagedFile(d) && !deleteIntent(d,false)
                && !tasks.hasDeleteIntent(d.getTenantId(),d.getKnowledgeId(),false);
    }
    boolean chunkEntry(Scope s,AiKnowledgeDocumentDO d) {
        if(!function(s.actor(),KNOWLEDGE_CHUNK_QUERY) || !sourceEligible(s,d) || !"SUCCESS".equals(d.getParseStatus())) return false;
        return policy.canKnowledge(s.actor(),s.library().getId(),READ_SOURCE) || s.managed() && hasChunkWrite(s.actor());
    }
    boolean hasChunkWrite(AiAccessContext actor) {
        return function(actor,KNOWLEDGE_CHUNK_CREATE)||function(actor,KNOWLEDGE_CHUNK_UPDATE)||function(actor,KNOWLEDGE_CHUNK_DELETE)||function(actor,KNOWLEDGE_CHUNK_ENABLE);
    }
    /** Local authorization and mapping proof; no remote IO. Historical snapshots may outlive parsing readiness. */
    public record EvidenceDocument(Integer version, Long revision, Long configId, String datasetId,
                                   String remoteDocumentId, boolean canReadSource, boolean canDownload) {}
    public EvidenceDocument evidenceDocument(AiAccessContext actor, Long knowledgeId, Long documentId, int version) {
        policy.requireFunction(actor, KNOWLEDGE_RETRIEVE);
        var k=policy.requireKnowledge(actor,knowledgeId,RETRIEVE); var c=configs.summary(actor.getTenantId());
        var d=documents.selectOne(docQuery(actor).eq("knowledge_id",knowledgeId).eq("id",documentId));
        var s=new Scope(actor,k,c,false,Set.of());
        if(d==null || !sourceEligible(s,d) || d.getVersion()==null || d.getVersion()<version
                || d.getRevision()==null || d.getRevision()<0 || !stableParseIntent(s,d,false))
            throw exception(RESOURCE_ACCESS_DENIED);
        boolean file=d.getVersion()==version && d.getFileSize()!=null && d.getFileSize()>0 && d.getFileSize()<=128L*1024*1024;
        boolean read=file && function(actor,KNOWLEDGE_DOCUMENT_QUERY) && policy.canKnowledge(actor,knowledgeId,READ_SOURCE) && previewType(d)!=null;
        boolean download=file && function(actor,KNOWLEDGE_DOCUMENT_DOWNLOAD) && policy.canKnowledge(actor,knowledgeId,DOWNLOAD);
        if(read || download) {
            var bound=tasks.selectList(tasks.tenant(d.getTenantId()).eq("knowledge_id",knowledgeId).eq("document_id",documentId)
                    .eq("remote_dataset_id",k.getRagflowDatasetId()).eq("config_id",c.getId())
                    .eq("result_document_id",d.getRagflowDocumentId()).eq("task_status",SUCCESS.name())
                    .in("operation",UPLOAD_DOCUMENT.name(),REPLACE_DOCUMENT.name()).last("LIMIT 2"));
            file=bound.size()==1 && bound.getFirst().getRequestMeta()!=null && Objects.equals(bound.getFirst().getRequestMeta().fileSize(),d.getFileSize())
                    && bound.getFirst().getRequestMeta().fileSha256()!=null && bound.getFirst().getRequestMeta().fileSha256().matches("[0-9a-f]{64}");
            read &= file; download &= file;
        }
        return new EvidenceDocument(d.getVersion(),d.getRevision(),c.getId(),k.getRagflowDatasetId(),d.getRagflowDocumentId(),read,download);
    }
    record Snapshot(Scope scope,AiKnowledgeDocumentDO document) {}
    Snapshot source(Long id,String permission,AiKnowledgeActionEnum action) {
        var u=actor(permission); var h=hint(u,id); policy.requireKnowledge(u,h.getKnowledgeId(),action);
        var k=library(u,h.getKnowledgeId(),false); var c=configs.summary(u.getTenantId());
        var d=documents.selectOne(docQuery(u).eq("knowledge_id",k.getId()).eq("id",id));
        var s=new Scope(u,k,c,false,Set.of(action.name()));
        if(d==null || !sourceEligible(s,d)) throw exception(RESOURCE_ACCESS_DENIED);
        return new Snapshot(s,d);
    }
    RagflowConnection connection(Snapshot a) {
        return configService.resolve(a.scope().actor(),a.scope().config().getId(),a.scope().config().getRevision());
    }
    void recheck(Snapshot a,String permission,AiKnowledgeActionEnum action) {
        recheck(a,permission,action,null);
    }
    private void recheck(Snapshot a,String permission,AiKnowledgeActionEnum action,Integer expectedVersion) {
        var b=source(a.document().getId(),permission,action); var x=a.document(); var y=b.document();
        requireVersion(y,expectedVersion);
        if(!Objects.equals(a.scope().actor().getUserId(),b.scope().actor().getUserId()) || !Objects.equals(x.getTenantId(),y.getTenantId())
                || !Objects.equals(x.getKnowledgeId(),y.getKnowledgeId()) || !Objects.equals(x.getRagflowDocumentId(),y.getRagflowDocumentId())
                || !Objects.equals(x.getVersion(),y.getVersion()) || !Objects.equals(x.getRevision(),y.getRevision())
                || !Objects.equals(x.getParseStatus(),y.getParseStatus()) || !Objects.equals(a.scope().library().getRevision(),b.scope().library().getRevision())
                || !Objects.equals(a.scope().library().getRagflowDatasetId(),b.scope().library().getRagflowDatasetId())
                || !Objects.equals(a.scope().config().getId(),b.scope().config().getId()) || !Objects.equals(a.scope().config().getRevision(),b.scope().config().getRevision())) throw exception(TASK_CONFLICT);
    }
    private static void requireVersion(AiKnowledgeDocumentDO document,Integer expectedVersion) {
        if(expectedVersion!=null && (expectedVersion<0 || !Objects.equals(document.getVersion(),expectedVersion)))
            throw exception(TASK_CONFLICT);
    }
    public void original(Long id,boolean preview,HttpServletResponse response) throws IOException {
        original(id,preview,null,response);
    }
    public void original(Long id,boolean preview,Integer expectedVersion,HttpServletResponse response) throws IOException {
        if(TransactionSynchronizationManager.isActualTransactionActive()) throw exception(TASK_CONFLICT);
        String permission=preview?KNOWLEDGE_DOCUMENT_QUERY:KNOWLEDGE_DOCUMENT_DOWNLOAD;
        var action=preview?READ_SOURCE:DOWNLOAD; var a=source(id,permission,action); var d=a.document();
        requireVersion(d,expectedVersion);
        String type=preview?previewType(d):"application/octet-stream";
        if(type==null || d.getFileSize()==null || d.getFileSize()<=0 || d.getFileSize()>128L*1024*1024) throw exception(DOCUMENT_FILE_INVALID);
        var bound=tasks.selectList(tasks.tenant(d.getTenantId()).eq("knowledge_id",d.getKnowledgeId()).eq("document_id",id)
                .eq("remote_dataset_id",a.scope().library().getRagflowDatasetId()).eq("config_id",a.scope().config().getId())
                .eq("result_document_id",d.getRagflowDocumentId()).eq("task_status",SUCCESS.name()).in("operation",UPLOAD_DOCUMENT.name(),REPLACE_DOCUMENT.name()).last("LIMIT 2"));
        if(bound.size()!=1 || bound.getFirst().getRequestMeta()==null || !Objects.equals(bound.getFirst().getRequestMeta().fileSize(),d.getFileSize())
                || bound.getFirst().getRequestMeta().fileSha256()==null || !bound.getFirst().getRequestMeta().fileSha256().matches("[0-9a-f]{64}")) throw exception(SYNC_FAILED);
        String digest=bound.getFirst().getRequestMeta().fileSha256();
        var c=connection(a);
        // Request-local bounded byte buffer; no publicly served temp file and no partial response on remote failure.
        byte[] bytes=new byte[Math.toIntExact(d.getFileSize())];
        int[] size={0};
        try {
            try {
                if(expectedVersion!=null) recheck(a,permission,action,expectedVersion);
                client.downloadDocument(c,a.scope().library().getRagflowDatasetId(),d.getRagflowDocumentId(),new java.io.OutputStream(){
                    @Override public void write(int value) throws IOException { if(size[0]>=bytes.length) throw new IOException(); bytes[size[0]++]=(byte)value; }
                    @Override public void write(byte[] b,int off,int len) throws IOException {
                        if(len>bytes.length-size[0]) throw new IOException();
                        System.arraycopy(b,off,bytes,size[0],len); size[0]+=len;
                    }
                });
            } catch(RagflowClientException ex) { throw exception(SYNC_FAILED); }
            if(size[0]!=bytes.length || !Objects.equals(digest,fileDigest(bytes))) throw exception(SYNC_FAILED);
            if(preview && !safePreview(d.getFileType(),bytes)) throw exception(DOCUMENT_FILE_INVALID);
            recheck(a,permission,action,expectedVersion);
            String filename=d.getName();
            if(filename==null || filename.isBlank() || filename.length()>255 || filename.startsWith(".") || filename.codePoints().anyMatch(ch->Character.isISOControl(ch)||Character.getType(ch)==Character.FORMAT||"/\\:\"<>|*?".indexOf(ch)>=0)) filename="document-"+d.getId()+"."+(d.getFileType()!=null && d.getFileType().matches("[a-z0-9]{1,12}")?d.getFileType():"bin");
            String ext=d.getFileType();
            if(ext!=null && ext.matches("[a-z0-9]{1,12}") && !filename.toLowerCase(Locale.ROOT).endsWith("."+ext)) filename="document-"+d.getId()+"."+ext;
            response.setContentType(type); response.setHeader("Content-Disposition",ContentDisposition.attachment().filename(filename,StandardCharsets.UTF_8).build().toString());
            response.setHeader("Cache-Control","no-store"); response.setHeader("X-Content-Type-Options","nosniff"); response.setHeader("Content-Security-Policy","default-src 'none'; sandbox");
            response.setContentLengthLong(bytes.length); response.getOutputStream().write(bytes);
        } finally { Arrays.fill(bytes,(byte)0); }
    }
    private static String fileDigest(byte[] bytes) {
        try { return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch(java.security.NoSuchAlgorithmException ex) { throw exception(SYNC_FAILED); }
    }
    private static boolean safePreview(String ext,byte[] bytes) {
        if(Set.of("txt","md","csv").contains(ext)) {
            try { var text=StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)); return text.chars().noneMatch(ch->ch==0); }
            catch(java.nio.charset.CharacterCodingException ex) { return false; }
        }
        return RagflowDocumentUploadPolicy.signature(ext,bytes,Math.min(bytes.length,16)) || "bmp".equals(ext) && bytes.length>=2 && bytes[0]=='B' && bytes[1]=='M';
    }

    public Long update(AiKnowledgeDocumentUpdateReqVO request) {
        var u=actor(KNOWLEDGE_DOCUMENT_UPDATE); var h=hint(u,request.id()); writeScope(u,h.getKnowledgeId(),KNOWLEDGE_DOCUMENT_UPDATE,false);
        if(request.name()==null || request.name().isBlank() || request.name().length()>255 || request.name().codePoints().anyMatch(Character::isISOControl)
                || request.status()==null || !Set.of(0,1).contains(request.status()) || request.parserType()!=null && !RagflowApiVersion.PARSERS.contains(request.parserType())) throw exception(DOCUMENT_CONFIG_INVALID);
        var fields=metadata(request.metadata());
        Map<String,Object> parser;
        try { parser=RagflowHttpClient.documentParserOptions(request.parserConfig()); } catch(RagflowClientException ex) { throw exception(DOCUMENT_CONFIG_INVALID); }
        Long taskId=tx(()->{
            var s=writeScope(actor(KNOWLEDGE_DOCUMENT_UPDATE),h.getKnowledgeId(),KNOWLEDGE_DOCUMENT_UPDATE,true);
            var row=lockedDoc(s,request.id()); guardRevision(row,request.revision()); requireIdle(s);
            if(!mutable(s,row,true) || !"READY".equals(row.getSyncStatus()) || !remote(row.getRagflowDocumentId())) throw exception(TASK_CONFLICT);
            // T07 omits empty document parser overrides. Reject resets it cannot prove, rather than clearing local intent only.
            if(row.getRagflowParserType()!=null && request.parserType()==null || row.getRagflowParserConfig()!=null && !row.getRagflowParserConfig().isEmpty()
                    && (parser==null || !parser.keySet().containsAll(row.getRagflowParserConfig().keySet()))) throw exception(DOCUMENT_CONFIG_INVALID);
            if(request.parserType()==null && parser!=null) throw exception(DOCUMENT_CONFIG_INVALID);
            boolean parserChanged=!Objects.equals(row.getRagflowParserType(),request.parserType())
                    || !Objects.equals(row.getRagflowParserConfig()==null||row.getRagflowParserConfig().isEmpty()?null:row.getRagflowParserConfig(),parser);
            long revision=Math.incrementExact(row.getRevision());
            var q=guard(row).set("name",request.name().strip()).set("status",request.status()).set("metadata",JsonUtils.toJsonString(fields))
                    .set("ragflow_parser_type",request.parserType()).set("ragflow_parser_config",parser==null?null:JsonUtils.toJsonString(parser))
                    .set("revision",revision).set("sync_status","PENDING").set("sync_error",null);
            if(parserChanged) { row.setVersion(Math.incrementExact(row.getVersion())); q.set("version",row.getVersion()).set("parse_status","PENDING")
                    .set("parse_progress",BigDecimal.ZERO).set("parse_message",null).set("chunk_count",0); }
            save(row,q); row.setRevision(revision);
            return enqueue(s,row,UPDATE_DOCUMENT,null,false);
        });
        try { executor.dispatch(taskId,null); } catch(RuntimeException ex) { /* task has committed; worker recovers */ }
        return taskId;
    }
}
