package cn.iocoder.yudao.module.enterpriseai.tool;

import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.AiAgentDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.AiAgentToolDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.agent.AiAgentToolMapper;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.model.*;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model.AiModelProviderSettings;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.*;
import cn.iocoder.yudao.module.enterpriseai.tool.registry.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.RESOURCE_ACCESS_DENIED;
import static cn.iocoder.yudao.module.enterpriseai.enums.permission.AiAgentActionEnum.USE;
import static cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model.AiModelProviderSettings.PLATFORM;
import static cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolResult.Status.*;
import static cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolResult.ErrorCode.ACCESS_DENIED;
import static cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolResult.ErrorCode.INVALID_ARGUMENTS;
import static cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolResult.ErrorCode.INVALID_RESULT;
import static cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolResult.ErrorCode.READ_FAILED;
import static cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolResult.ErrorCode.CALL_LIMIT;
import static cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolResult.ErrorCode.BUSY;

/** Internal callback assembly for reviewed information reads. No HTTP execution endpoint, tool loop, or default registration. */
@Component("enterpriseAiToolProvider")
public final class AiToolProvider {
    private static final int MAX_OUTPUT_CHARS = 16000, MAX_EVIDENCE = 16, MAX_NODES = 256;
    private static final JsonMapper JSON = JsonMapper.builder().build();
    @Resource private AiToolRegistry registry;
    @Resource private AiAccessPolicyService policy;
    @Resource private AiAgentToolMapper relations;
    @Resource private AiModelMapper models;
    @Resource private AiModelProviderMapper providers;
    @Resource private AiModelProviderSettings settings;
    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(0, 8, 30, TimeUnit.SECONDS,
            new SynchronousQueue<>(), task -> {
                Thread thread = new Thread(task, "enterprise-ai-information-tool"); thread.setDaemon(true); return thread;
            }, new ThreadPoolExecutor.AbortPolicy());
    private final ThreadLocal<Boolean> inToolWorker = new ThreadLocal<>();
    private <T> T worker(AiToolContext round, Callable<T> task) {
        inToolWorker.set(true);
        try { return round.asActor(task); }
        finally { inToolWorker.remove(); }
    }
    private record Selection(Long toolId, Long revision, AiToolRegistry.Definition definition, int timeoutMs) {}
    private record ModelIdentity(Long modelId, Long providerId) {}

    public List<ToolCallback> callbacks(AiToolContext round) {
        if (round == null || !round.hasEvidenceGate() || registry.codes().isEmpty() || round.execution().stopped() || round.authExpired()
                || Boolean.TRUE.equals(inToolWorker.get())) return List.of();
        try {
            return round.asActor(() -> {
                AiToolExecutionContext ctx = fresh(round.execution(), round.execution().deadline());
                ModelIdentity model = requireAgentModel(ctx);
                List<ToolCallback> callbacks = new ArrayList<>();
                Set<Long> allowed = policy.listToolIds(ctx.actor());
                if (allowed.isEmpty()) return List.of();
                for (AiAgentToolDO binding : relations.bindings(ctx.tenantId(), ctx.agentId(), false)) {
                    if (ctx.stopped()) return List.of();
                    if (!Objects.equals(binding.getStatus(), 0) || !allowed.contains(binding.getToolId())) continue;
                    try {
                        AiToolDO row = policy.requireBoundTool(ctx.actor(), ctx.agentId(), binding.getToolId());
                        var definition = registry.find(row.getName());
                        if (definition == null || row.getRevision() == null || row.getRevision() < 0) continue;
                        int timeout = row.getTimeoutMs() == null ? definition.defaultTimeoutMs() : row.getTimeoutMs();
                        if (!definition.validTimeout(timeout)) continue;
                        Selection selection = new Selection(row.getId(), row.getRevision(), definition, timeout);
                        // Even assembly runs the code-level eligibility check through the bounded executor.
                        long remaining = remainingMs(ctx, timeout);
                        if (remaining <= 0) return List.of();
                        Instant limit = Instant.now().plusMillis(remaining);
                        Future<Boolean> eligible = executor.submit(() -> worker(round, () -> {
                            AiToolExecutionContext current = fresh(ctx, limit);
                            requireCurrent(current, selection, model);
                            return !current.stopped() && definition.implementation().canUse(current) && !current.stopped();
                        }));
                        try {
                            if (eligible.get(remainingMs(ctx, timeout), TimeUnit.MILLISECONDS) && !ctx.stopped()
                                    && Instant.now().isBefore(limit) && !round.authExpired()) callbacks.add(callback(round, selection, model));
                        } finally { if (!eligible.isDone()) eligible.cancel(true); }
                    } catch (InterruptedException ex) { Thread.currentThread().interrupt(); return List.of(); }
                    catch (ExecutionException | TimeoutException | RuntimeException ex) { /* Definition not currently eligible. */ }
                }
                return ctx.stopped() || round.authExpired() ? List.of() : List.copyOf(callbacks);
            });
        } catch (RuntimeException ex) { return List.of(); }
    }
    private ToolCallback callback(AiToolContext round, Selection selection, ModelIdentity model) {
        var definition = selection.definition();
        ToolDefinition metadata = ToolDefinition.builder().name(definition.code()).description(definition.description())
                .inputSchema(definition.inputSchema()).build();
        return new ToolCallback() {
            @Override public ToolDefinition getToolDefinition() { return metadata; }
            @Override public String call(String input) { return invoke(round, selection, model, input); }
            // Model/tool-context values must never override the original trusted round.
            @Override public String call(String input, org.springframework.ai.chat.model.ToolContext ignored) { return call(input); }
        };
    }
    private String invoke(AiToolContext round, Selection selection, ModelIdentity model, String input) {
        if (!round.tryAcquireCall()) {
            round.recorder().recordOverLimit();
            return output(AiToolResult.failure(LIMIT, CALL_LIMIT));
        }
        long start = System.nanoTime();
        AiToolResult result;
        Future<AiToolResult> future = null;
        Instant invocationLimit = null;
        try {
            AiToolExecutionContext ctx = round.execution();
            if (round.authExpired() || Boolean.TRUE.equals(inToolWorker.get())) result = AiToolResult.failure(DENIED, ACCESS_DENIED);
            else if (ctx.stopped() || remainingMs(ctx, selection.timeoutMs()) <= 0) result = stopped(ctx);
            else {
                long allowed = remainingMs(ctx, selection.timeoutMs());
                Instant limit = Instant.now().plusMillis(allowed);
                invocationLimit=limit;
                future = executor.submit(() -> worker(round, () -> {
                    round.recheckEvidence();
                    AiToolResult checked=execute(ctx, selection, model, input, limit);
                    if(checked.status()==SUCCESS || checked.status()==PARTIAL) {
                        requireCurrent(fresh(ctx,limit),selection,model);
                        checked=round.registerTool(checked);
                        requireCurrent(fresh(ctx,limit),selection,model);
                    }
                    return checked;
                }));
                // Poll only to observe cancellation; the absolute deadline never resets.
                while (true) {
                    if (round.authExpired()) { result = AiToolResult.failure(DENIED, ACCESS_DENIED); break; }
                    if (ctx.cancelled()) { result = AiToolResult.failure(CANCELLED, AiToolResult.ErrorCode.CANCELLED); break; }
                    long remaining = Duration.between(Instant.now(), limit).toMillis();
                    if (remaining <= 0 || System.nanoTime() - start >= TimeUnit.MILLISECONDS.toNanos(allowed)) {
                        result = AiToolResult.failure(TIMEOUT, AiToolResult.ErrorCode.TIMEOUT); break;
                    }
                    try { result = future.get(Math.min(remaining, 50), TimeUnit.MILLISECONDS); break; }
                    catch (TimeoutException ex) { /* Recheck cancellation and deadline. */ }
                }
                if (round.authExpired()) result = AiToolResult.failure(DENIED, ACCESS_DENIED);
                else if (ctx.stopped()) result = stopped(ctx);
                else if (!Instant.now().isBefore(limit) || System.nanoTime() - start >= TimeUnit.MILLISECONDS.toNanos(allowed))
                    result = AiToolResult.failure(TIMEOUT, AiToolResult.ErrorCode.TIMEOUT);
            }
        } catch (RejectedExecutionException ex) { result = AiToolResult.failure(FAILED, BUSY); }
        catch (InterruptedException ex) { Thread.currentThread().interrupt(); result = AiToolResult.failure(CANCELLED, AiToolResult.ErrorCode.CANCELLED); }
        catch (ExecutionException | RuntimeException ex) { result = AiToolResult.failure(FAILED, READ_FAILED); }
        finally { if (future != null && !future.isDone()) future.cancel(true); }
        if (result.status()==SUCCESS || result.status()==PARTIAL) {
            Instant limit=invocationLimit;
            try { round.asActor(()->{ round.recheckEvidence(); requireCurrent(fresh(round.execution(),limit),selection,model); return null; }); }
            catch(RuntimeException ex) { result=AiToolResult.failure(DENIED,ACCESS_DENIED); }
            if(round.authExpired()) result=AiToolResult.failure(DENIED,ACCESS_DENIED);
            else if(round.execution().stopped()) result=stopped(round.execution());
            else if(limit==null || !Instant.now().isBefore(limit)) result=AiToolResult.failure(TIMEOUT,AiToolResult.ErrorCode.TIMEOUT);
            else if(output(result).length()>MAX_OUTPUT_CHARS) result=AiToolResult.failure(FAILED,INVALID_RESULT);
        }
        round.recorder().record(selection.definition().code(), TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start), result);
        return output(result);
    }
    private AiToolResult execute(AiToolExecutionContext original, Selection selection, ModelIdentity model, String input, Instant limit) {
        AiToolExecutionContext ctx;
        try {
            ctx = fresh(original, limit);
            if (ctx.stopped()) return stopped(ctx);
            requireCurrent(ctx, selection, model);
        } catch (RuntimeException ex) { return AiToolResult.failure(DENIED, ACCESS_DENIED); }
        Map<String, Object> arguments;
        try { arguments = AiToolArguments.parseArguments(selection.definition().inputSchema(), input); }
        catch (RuntimeException ex) { return AiToolResult.failure(FAILED, INVALID_ARGUMENTS); }
        AiRegisteredTool implementation = selection.definition().implementation();
        try {
            if (!implementation.canUse(ctx) || !implementation.canRead(ctx, arguments)) return AiToolResult.failure(DENIED, ACCESS_DENIED);
            if (ctx.stopped()) return stopped(ctx);
            AiToolResult result = implementation.execute(ctx, arguments);
            if (ctx.stopped()) return stopped(ctx);
            ctx = fresh(original, limit);
            requireCurrent(ctx, selection, model);
            if (!implementation.canUse(ctx) || !implementation.canRead(ctx, arguments)) return AiToolResult.failure(DENIED, ACCESS_DENIED);
            AiToolResult checked = verify(ctx, implementation, selection.definition().code(), arguments, result);
            requireCurrent(fresh(original, limit), selection, model);
            return ctx.stopped() ? stopped(ctx) : checked;
        } catch (RuntimeException ex) { return AiToolResult.failure(FAILED, READ_FAILED); }
    }
    private AiToolExecutionContext fresh(AiToolExecutionContext original, Instant deadline) {
        // Prevent login-user permission-cache reuse in long running read calls.
        LoginUser login = SecurityFrameworkUtils.getLoginUser();
        if (login == null || (login.getExpiresTime() != null && !LocalDateTime.now().isBefore(login.getExpiresTime())))
            throw exception(RESOURCE_ACCESS_DENIED);
        login.setContext(null);
        AiAccessContext actor = policy.context();
        AiToolExecutionContext current = original.withActorAndDeadline(actor, deadline);
        login.setContext(null);
        Map<String, String> info = new HashMap<>(login.getInfo() == null ? Map.of() : login.getInfo());
        if (actor.getDeptId() == null) info.remove(LoginUser.INFO_KEY_DEPT_ID);
        else info.put(LoginUser.INFO_KEY_DEPT_ID, actor.getDeptId().toString());
        login.setInfo(info);
        return current;
    }
    private ModelIdentity requireAgentModel(AiToolExecutionContext ctx) {
        if (ctx.stopped()) throw exception(RESOURCE_ACCESS_DENIED);
        policy.requireFunction(ctx.actor(), AGENT_USE); policy.requireFunction(ctx.actor(), TOOL_USE);
        AiAgentDO agent = policy.requireAgent(ctx.actor(), ctx.agentId(), USE);
        if (!Objects.equals(agent.getRevision(), ctx.agentRevision()) || !Boolean.TRUE.equals(agent.getToolEnabled())
                || agent.getModelId() == null || agent.getProviderId() == null) throw exception(RESOURCE_ACCESS_DENIED);
        AiModelDO model = models.selectOne(new QueryWrapper<AiModelDO>().eq("tenant_id", ctx.tenantId()).eq("id", agent.getModelId())
                .eq("provider_id", agent.getProviderId()).eq("status", 0).eq("type", 1));
        AiModelProviderDO provider = providers.selectOne(new QueryWrapper<AiModelProviderDO>().eq("tenant_id", ctx.tenantId())
                .eq("id", agent.getProviderId()).eq("status", 0).select("id", "tenant_id", "platform", "status", "revision", "url"));
        if (model == null || !PLATFORM.equals(model.getPlatform()) || model.getModel() == null || model.getModel().isBlank()
                || model.getInputModalities() == null || !model.getInputModalities().contains("TEXT")
                || !Boolean.TRUE.equals(model.getSupportsTools()) || !Boolean.TRUE.equals(model.getSupportsStreaming())
                || provider == null || provider.getRevision() == null || !PLATFORM.equals(provider.getPlatform())) throw exception(RESOURCE_ACCESS_DENIED);
        settings.requireAllowedUrl(provider.getUrl());
        return new ModelIdentity(model.getId(), provider.getId());
    }
    private void requireCurrent(AiToolExecutionContext ctx, Selection selection, ModelIdentity model) {
        if (!model.equals(requireAgentModel(ctx))) throw exception(RESOURCE_ACCESS_DENIED);
        AiToolDO current = policy.requireBoundTool(ctx.actor(), ctx.agentId(), selection.toolId());
        var def = registry.find(current.getName());
        if (def != selection.definition() || !Objects.equals(current.getRevision(), selection.revision())
                || (current.getTimeoutMs() == null ? def.defaultTimeoutMs() : current.getTimeoutMs()) != selection.timeoutMs())
            throw exception(RESOURCE_ACCESS_DENIED);
    }
    private AiToolResult verify(AiToolExecutionContext ctx, AiRegisteredTool implementation, String code,
                               Map<String, Object> args, AiToolResult result) {
        if (result == null) return AiToolResult.failure(FAILED, INVALID_RESULT);
        if (result.status() == NO_MATCH) {
            if (result.data() != null || !result.evidenceRefs().isEmpty() || result.errorCode() != null
                    || !implementation.verifyResult(ctx, args, result)) return AiToolResult.failure(FAILED, INVALID_RESULT);
            return new AiToolResult(NO_MATCH, "无匹配资料", null, List.of(), null);
        }
        if (result.status() != SUCCESS && result.status() != PARTIAL) return AiToolResult.failure(FAILED, READ_FAILED);
        if (result.errorCode() != null || result.summary() == null || result.summary().length() > 2000 || result.summary().isBlank()
                || result.evidenceRefs().isEmpty() || result.evidenceRefs().size() > MAX_EVIDENCE || !bounded(result.data(), 0, new int[]{0, 0}))
            return AiToolResult.failure(FAILED, INVALID_RESULT);
        Set<DependencyRef> dependencies = new HashSet<>();
        for (AiEvidence evidence : result.evidenceRefs()) {
            if (ctx.stopped() || evidence.sourceType() != AiEvidence.SourceType.TOOL || !code.equals(evidence.toolCode())
                    || evidence.knowledgeId() != null || evidence.documentId() != null || evidence.documentVersion() != null || evidence.remoteChunkId() != null
                    || evidence.title().length() > 500 || evidence.excerpt().length() > 2000
                    || evidence.dependencies().size() > MAX_EVIDENCE || !bounded(evidence.location(), 0, new int[]{0, 0}))
                return AiToolResult.failure(FAILED, INVALID_RESULT);
            for (DependencyRef ref : evidence.dependencies()) {
                if (ref.kind() != DependencyRef.Kind.TOOL || !code.equals(ref.toolCode()) || !implementation.canReadDependency(ctx, ref))
                    return AiToolResult.failure(DENIED, ACCESS_DENIED);
                dependencies.add(ref);
                if (dependencies.size() > MAX_EVIDENCE) return AiToolResult.failure(FAILED, INVALID_RESULT);
            }
        }
        if (!implementation.verifyResult(ctx, args, result)) return AiToolResult.failure(FAILED, INVALID_RESULT);
        AiToolResult detached = new AiToolResult(result.status(), result.summary(), result.data() == null ? null : result.data().deepCopy(), result.evidenceRefs(), null);
        if (output(detached).length() > MAX_OUTPUT_CHARS) return AiToolResult.failure(FAILED, INVALID_RESULT);
        return detached;
    }
    private static boolean bounded(JsonNode node, int depth, int[] budget) {
        if (node == null) return true;
        if (depth > 6 || ++budget[0] > MAX_NODES) return false;
        if (node.isObject()) {
            for (String key : node.propertyNames()) {
                if (key.length() > 100 || (budget[1] += key.length()) > MAX_OUTPUT_CHARS || !bounded(node.path(key), depth + 1, budget)) return false;
            }
        } else if (node.isArray()) {
            for (JsonNode child : node) if (!bounded(child, depth + 1, budget)) return false;
        } else if (node.isTextual()) {
            int length = node.asString().length();
            if (length > 2000 || (budget[1] += length) > MAX_OUTPUT_CHARS) return false;
        } else if (node.isNumber()) {
            if (!Double.isFinite(node.asDouble()) || node.decimalValue().precision() > 32 || Math.abs((long) node.decimalValue().scale()) > 32) return false;
        } else if (!node.isBoolean() && !node.isNull()) return false;
        return true;
    }
    private static long remainingMs(AiToolExecutionContext ctx, int timeoutMs) {
        return Math.max(0, Math.min(timeoutMs, Duration.between(Instant.now(), ctx.deadline()).toMillis()));
    }
    private static AiToolResult stopped(AiToolExecutionContext ctx) {
        return ctx.cancelled() ? AiToolResult.failure(CANCELLED, AiToolResult.ErrorCode.CANCELLED) : AiToolResult.failure(TIMEOUT, AiToolResult.ErrorCode.TIMEOUT);
    }
    /** Only the verified model-facing data, never raw input, internal dependencies, or provider exception text. */
    private static String output(AiToolResult result) {
        var node = JSON.createObjectNode().put("status", result.status().name());
        if (result.errorCode() != null) node.put("errorCode", result.errorCode().name());
        if (result.summary() != null) node.put("summary", result.summary());
        if (result.data() != null) node.set("data", result.data());
        // Only durable global references; no internal resource identifiers or dependencies in the model projection.
        if (!result.evidenceRefs().isEmpty()) {
            var refs=node.putArray("refs");
            for(var evidence:result.evidenceRefs()) refs.addObject().put("refNo",evidence.refNo())
                    .put("title",evidence.title()).put("excerpt",evidence.excerpt());
        }
        return JSON.writeValueAsString(node);
    }
    @PreDestroy public void close() { executor.shutdownNow(); }
}
