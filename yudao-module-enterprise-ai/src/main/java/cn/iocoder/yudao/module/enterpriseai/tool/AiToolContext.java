package cn.iocoder.yudao.module.enterpriseai.tool;

import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolExecutionContext;
import cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolResult;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiEvidence;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiEvidenceService;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RetrievalResult;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;

/** Exactly one instance per accepted generation round, shared by all callbacks (including future knowledge retrieval).
 * Capture the real authenticated user at trusted round acceptance, without carrying tokens or cached permission decisions.
 * T24 is responsible for constructing this once from a persisted accepted session/message and rechecking the round on output.
 */
public final class AiToolContext {
    public static final int MAX_CALLS = 8;
    private final AiToolExecutionContext execution;
    private final LoginUser authenticatedUser;
    private final AiEvidenceService evidenceService;
    private final AiEvidenceService.Round evidenceRound;
    private final AtomicInteger calls = new AtomicInteger();
    private final AiToolCallbackRecorder recorder = new AiToolCallbackRecorder();

    private final cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RetrievalScope knowledgeScope;
    private final cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowKnowledgeRetrievalService.Budget knowledgeBudget =
            new cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowKnowledgeRetrievalService.Budget();

    public AiToolContext(AiToolExecutionContext execution) { this(execution,null); }
    /** Future T24 supplies the immutable scope accepted for this exact round; never model-supplied. */
    public AiToolContext(AiToolExecutionContext execution,
            cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RetrievalScope knowledgeScope) {
        this(execution,knowledgeScope,null,null,null);
    }
    /** The trusted runtime supplies the real persisted request ID and durable service, not tool arguments. */
    public AiToolContext(AiToolExecutionContext execution,
            cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RetrievalScope knowledgeScope,
            AiEvidenceService evidenceService,String requestId,String workerToken) {
        this.execution = Objects.requireNonNull(execution);
        if ((evidenceService==null)!=(requestId==null) || (evidenceService==null)!=(workerToken==null)) throw new IllegalArgumentException("Invalid evidence gate");
        this.evidenceService=evidenceService;
        this.evidenceRound=evidenceService==null?null:new AiEvidenceService.Round(execution.actor(),execution.agentId(),
                execution.sessionId(),execution.messageId(),requestId,execution.agentRevision(),workerToken);
        if (knowledgeScope != null && (!Objects.equals(knowledgeScope.tenantId(),execution.tenantId())
                || !Objects.equals(knowledgeScope.userId(),execution.userId()) || !Objects.equals(knowledgeScope.agentId(),execution.agentId())
                || !Objects.equals(knowledgeScope.agentRevision(),execution.agentRevision()))) throw new IllegalArgumentException("Invalid accepted knowledge scope");
        this.knowledgeScope=knowledgeScope;
        LoginUser login = SecurityFrameworkUtils.getLoginUser();
        if (login == null || SecurityFrameworkUtils.getAuthentication() == null
                || !SecurityFrameworkUtils.getAuthentication().isAuthenticated() || SecurityFrameworkUtils.skipPermissionCheck()
                || !Objects.equals(login.getId(), execution.userId())
                || (TenantUtils.isTenantEnable() && (TenantContextHolder.isIgnore()
                        || !Objects.equals(TenantContextHolder.getTenantId(), execution.tenantId())
                        || !Objects.equals(login.getTenantId(), execution.tenantId())))) {
            throw new IllegalArgumentException("Tool round requires real authenticated identity");
        }
        this.authenticatedUser = copy(login);
    }
    public boolean hasEvidenceGate() { return evidenceService!=null; }
    public void recheckEvidence() {
        if(!hasEvidenceGate() || execution.stopped() || authExpired()) throw new IllegalStateException("Evidence gate unavailable");
        evidenceService.recheckDependencies(evidenceRound,knowledgeScope);
        if(execution.stopped() || authExpired()) throw new IllegalStateException("Evidence gate unavailable");
    }
    public List<AiEvidence> registerKnowledge(RetrievalResult actual) {
        recheckEvidence();
        var registered=evidenceService.appendKnowledge(evidenceRound,actual);
        recheckEvidence(); return registered;
    }
    public AiToolResult registerTool(AiToolResult verified) {
        recheckEvidence();
        var registered=evidenceService.appendTool(evidenceRound,verified);
        recheckEvidence();
        return new AiToolResult(verified.status(),verified.summary(),verified.data(),registered,null);
    }
    public AiToolExecutionContext execution() { return execution; }
    public AiToolCallbackRecorder recorder() { return recorder; }
    public cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RetrievalScope knowledgeScope() { return knowledgeScope; }
    public cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowKnowledgeRetrievalService.Budget knowledgeBudget() { return knowledgeBudget; }
    public boolean tryAcquireCall() {
        return calls.getAndUpdate(n -> Math.min(MAX_CALLS, n + 1)) < MAX_CALLS;
    }
    private static LoginUser copy(LoginUser source) {
        LoginUser user = new LoginUser();
        user.setId(source.getId()); user.setTenantId(source.getTenantId()); user.setUserType(source.getUserType());
        user.setExpiresTime(source.getExpiresTime()); user.setVisitTenantId(source.getVisitTenantId());
        user.setScopes(source.getScopes() == null ? null : List.copyOf(source.getScopes()));
        // Keep no login-user context/cache, token, or request object.
        user.setInfo(source.getInfo() == null ? new HashMap<>() : new HashMap<>(source.getInfo()));
        return user;
    }
    public boolean authExpired() {
        return authenticatedUser.getExpiresTime() != null && !LocalDateTime.now().isBefore(authenticatedUser.getExpiresTime());
    }
    public <T> T asActor(Callable<T> task) {
        if (authExpired())
            throw new IllegalStateException("Tool round authentication expired");
        return TenantUtils.execute(execution.tenantId(), () -> {
            var previous = SecurityContextHolder.getContext();
            var isolated = SecurityContextHolder.createEmptyContext();
            isolated.setAuthentication(new UsernamePasswordAuthenticationToken(copy(authenticatedUser), null, List.of()));
            SecurityContextHolder.setContext(isolated);
            try { return task.call(); }
            finally { SecurityContextHolder.setContext(previous); }
        });
    }
}
