package cn.iocoder.yudao.module.enterpriseai.service.session.orchestration;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiModelProviderDO;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.AiToolDO;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.model.AiModelProviderMapper;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.model.AiToolMapper;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.session.AiSessionMessageMapper;
import cn.iocoder.yudao.module.enterpriseai.enums.session.AiAnswerModeEnum;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model.AiModelFactoryImpl;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model.AiModelFactoryImpl.ModelIdentity;
import cn.iocoder.yudao.module.enterpriseai.service.agent.AiAgentService;
import cn.iocoder.yudao.module.enterpriseai.service.permission.AiAccessPolicyService;
import cn.iocoder.yudao.module.enterpriseai.service.session.AiSessionAccess;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.*;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiEvidenceService.Round;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiHistoryAccessService.AuthorizedHistory;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiHistoryAccessService.PlanningRound;
import cn.iocoder.yudao.module.enterpriseai.service.session.orchestration.AiQueryRewriteService.*;
import cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolExecutionContext;
import cn.iocoder.yudao.module.enterpriseai.tool.registry.AiToolRegistry;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.TOOL_USE;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model.AiModelProviderSettings.PLATFORM;
import static cn.iocoder.yudao.module.enterpriseai.service.session.orchestration.AiQueryRewriteService.*;

/** T22 internal entry point. T24 must acquire the durable worker lease before calling it, never on a replay receipt. */
@Service
public class AiIntentRecognitionService {
    private static final int MAX_DIRECTORY = 100, MAX_OUTPUT = 1024;
    @Resource private AiSessionAccess access;
    @Resource private AiHistoryAccessService history;
    @Resource private AiEvidenceService evidence;
    @Resource private AiAgentService agents;
    @Resource private AiModelProviderMapper providers;
    @Resource private AiSessionMessageMapper messages;
    @Resource private AiAccessPolicyService policy;
    @Resource private AiToolRegistry registry;
    @Resource private AiToolMapper tools;
    @Resource private AiModelFactoryImpl factory;
    @Resource private AiQueryRewriteService rewrite;
    @Resource private AiAnswerPolicyService answers;

    private record Key(Long tenant, Long message) {}
    private final Set<Key> inFlight = ConcurrentHashMap.newKeySet();
    private record EligibleTool(Long id, Long revision, ToolSummary summary) {}
    private record Snapshot(PlanningRound state, ModelIdentity model, Long providerRevision, AiAnswerModeEnum mode,
                            List<KnowledgeSummary> knowledge, List<EligibleTool> tools) {
        boolean knowledgeAvailable() { return state.scope().knowledges().values().stream().anyMatch(k -> !k.documents().isEmpty()); }
        boolean toolAvailable() { return !tools.isEmpty(); }
    }
    private record Input(String json, AuthorizedHistory history, int output) {}

    /** Only persisted round identity and trusted worker controls are accepted. Never accept a caller question, history or scope. */
    public AiIntentPlan plan(Round round, Instant deadline, BooleanSupplier cancellation, Runnable beforeCall) {
        if (round == null || deadline == null || cancellation == null) throw exception(MESSAGE_CONFIG_INVALID);
        check(deadline, cancellation);
        var key = new Key(round.actor().getTenantId(), round.messageId());
        if (!inFlight.add(key)) throw exception(MESSAGE_GENERATING);
        try {
            return planOnce(round, deadline, cancellation, beforeCall);
        } finally { inFlight.remove(key); }
    }

    private AiIntentPlan planOnce(Round round, Instant deadline, BooleanSupplier cancellation, Runnable beforeCall) {
        Snapshot initial = snapshot(round, false, deadline, cancellation);
        requireUnplanned(initial);
        String question = initial.state().question();
        var guidance = answers.guidance(question);
        Input input = guidance == null ? input(round, initial, deadline, cancellation) : null;
        AuthorizedHistory selected = input == null ? null : input.history();
        // Explicit known initialization even for a skipped call. Never remove dependencies once delivered.
        check(deadline, cancellation);
        if (selected == null) evidence.initialize(round);
        else evidence.prepare(round, selected);
        verify(round, initial, selected, null, false, deadline, cancellation);

        Proposal proposal = null;
        AiIntentPlan.Usage usage = null;
        if (input != null) {
            var model = factory.getPlanningChatModel(initial.state().actor(), round.agentId(), round.agentRevision(),
                    initial.model(), initial.providerRevision(), input.output(), deadline, cancellation);
            // Recheck after factory construction, immediately before any authorized history leaves this process.
            verify(round, initial, selected, null, false, deadline, cancellation);
            ChatResponse response = null;
            beforeCall.run();
            try {
                response = model.call(new Prompt(List.of(new SystemMessage(SYSTEM), new UserMessage(input.json()))));
            } catch (ServiceException ex) {
                // Only an ordinary model-call failure, never authorization/configuration/persistence or cancellation.
                if (!Objects.equals(ex.getCode(), MODEL_CALL_FAILED.getCode())) throw ex;
            }
            verify(round, initial, selected, null, false, deadline, cancellation);
            usage = usage(response);
            if (response != null && response.getResults() != null && response.getResults().size() == 1
                    && !response.hasToolCalls() && response.getResult() != null && response.getResult().getOutput() != null)
                proposal = rewrite.parse(response.getResult().getOutput().getText());
        }
        Rewrite normalized = proposal == null ? rewrite.original(question) : new Rewrite(proposal.question(), false);
        boolean historyTool = selected != null && selected.dependencies().stream().anyMatch(d -> d.kind() == DependencyRef.Kind.TOOL);
        // Missing history is not proof of independence. Even authorized prior enterprise dependencies disqualify GENERAL.
        boolean contextual = initial.state().hasPriorTurns() && (selected == null || selected.messages().isEmpty()
                || !selected.dependencies().isEmpty());
        String lower = question.toLowerCase(Locale.ROOT);
        contextual |= initial.knowledge().stream().anyMatch(k -> lower.contains(k.name().toLowerCase(Locale.ROOT)))
                || initial.tools().stream().anyMatch(t -> lower.contains(t.summary().name().toLowerCase(Locale.ROOT)));
        AiIntentPlan result = answers.decide(initial.mode(), question, normalized, proposal, contextual,
                historyTool, initial.knowledgeAvailable(), initial.toolAvailable(), input != null, guidance, usage);
        persist(round, initial, selected, result, deadline, cancellation);
        return result;
    }

    private Snapshot snapshot(Round round, boolean lock, Instant deadline, BooleanSupplier cancellation) {
        check(deadline, cancellation);
        var login = SecurityFrameworkUtils.getLoginUser();
        if (login == null || SecurityFrameworkUtils.getAuthentication() == null
                || !SecurityFrameworkUtils.getAuthentication().isAuthenticated() || SecurityFrameworkUtils.skipPermissionCheck()
                || !Objects.equals(login.getId(), round.actor().getUserId())) throw exception(RESOURCE_ACCESS_DENIED);
        var state = history.planningRound(round, lock);
        var row = state.message();
        if (!validOriginal(state.question())) throw exception(MESSAGE_CONFIG_INVALID);
        var model = agents.usableModel(state.actor(), state.agent());
        if (model == null || !Objects.equals(row.getModelId(), model.getId()) || !Objects.equals(row.getProviderId(), model.getProviderId())
                || !Objects.equals(row.getModel(), model.getModel())) throw exception(SESSION_REVISION_CONFLICT);
        // No credentials or provider URL in the planner; factory resolves and validates those independently.
        var provider = providers.selectOne(new QueryWrapper<AiModelProviderDO>().eq("tenant_id", state.actor().getTenantId())
                .eq("id", model.getProviderId()).eq("status", 0).select("id", "tenant_id", "status", "platform", "revision"));
        if (provider == null || provider.getRevision() == null || provider.getRevision() < 0 || !PLATFORM.equals(provider.getPlatform()))
            throw exception(RESOURCE_NOT_AVAILABLE);
        AiAnswerModeEnum mode;
        try { mode = AiAnswerModeEnum.valueOf(state.agent().getAnswerMode()); }
        catch (IllegalArgumentException | NullPointerException ex) { throw exception(AGENT_CONFIG_INVALID); }
        List<KnowledgeSummary> knowledge = state.scope().knowledges().values().stream().limit(MAX_DIRECTORY)
                .filter(k -> plain(k.name()) && k.name().length() <= 255)
                .map(k -> new KnowledgeSummary(k.name(), !k.documents().isEmpty())).toList();
        List<EligibleTool> availableTools = toolDirectory(round, state, deadline, cancellation);
        check(deadline, cancellation);
        return new Snapshot(state, ModelIdentity.of(model), provider.getRevision(), mode, knowledge, availableTools);
    }

    private List<EligibleTool> toolDirectory(Round round, PlanningRound state, Instant deadline, BooleanSupplier cancellation) {
        if (!Boolean.TRUE.equals(state.agent().getToolEnabled()) || registry.codes().isEmpty()
                || !access.hasFunction(state.actor(), TOOL_USE)) return List.of();
        List<EligibleTool> result = new ArrayList<>();
        // Real registry order is deterministic. No schema, callbacks, local/remote identifiers or tool execution in the prompt.
        for (var definition : registry.definitions()) {
            check(deadline, cancellation);
            if (result.size() >= MAX_DIRECTORY) break;
            var row = tools.selectOne(new QueryWrapper<AiToolDO>().eq("tenant_id", state.actor().getTenantId())
                    .eq("name", definition.code()).eq("status", 0));
            if (row == null) continue;
            AiToolDO approved;
            try { approved = policy.requireBoundTool(state.actor(), round.agentId(), row.getId()); }
            catch (ServiceException ex) {
                if (!Objects.equals(ex.getCode(), RESOURCE_ACCESS_DENIED.getCode())) throw ex;
                continue;
            }
            if (!Objects.equals(approved.getName(), definition.code()) || !plain(definition.description())) continue;
            int timeout = approved.getTimeoutMs() == null ? definition.defaultTimeoutMs() : approved.getTimeoutMs();
            if (!definition.validTimeout(timeout)) continue;
            Instant local = Instant.now().plusMillis(timeout);
            var ctx = new AiToolExecutionContext(state.actor(), round.agentId(), round.sessionId(), round.messageId(),
                    round.agentRevision(), local.isBefore(deadline) ? local : deadline, cancellation);
            // canUse is a code-owned authorization predicate, not a tool invocation or argument selection.
            boolean eligible = definition.implementation().canUse(ctx);
            check(deadline, cancellation);
            if (eligible && !ctx.stopped()) result.add(new EligibleTool(approved.getId(), approved.getRevision(),
                    new ToolSummary(definition.code(), definition.description())));
        }
        return List.copyOf(result);
    }

    private Input input(Round round, Snapshot initial, Instant deadline, BooleanSupplier cancellation) {
        var agent = initial.state().agent();
        int output = MAX_OUTPUT;
        if (initial.model().maxTokens() != null) output = Math.min(output, initial.model().maxTokens());
        if (agent.getMaxTokens() != null) output = Math.min(output, agent.getMaxTokens());
        int budget = MAX_INPUT;
        if (agent.getContextTokenBudget() != null) budget = Math.min(budget, agent.getContextTokenBudget());
        if (initial.model().contextLimit() != null) {
            output = Math.min(output, initial.model().contextLimit() / 4);
            budget = Math.min(budget, initial.model().contextLimit() - output);
        }
        if (output <= 0 || budget <= 0) return null;
        String question = initial.state().question(), mode = initial.mode().name();
        String json = rewrite.input(question, mode, null, List.of(), List.of());
        // The full original question must fit. No lossy question truncation before the planning model.
        if (rewrite.cost(json) > budget) return null;
        int maxMessages = agent.getContextMaxMessages() == null ? 20 : agent.getContextMaxMessages();
        // Use conservative byte cost for history selection; check exact serialized cost and shrink complete turns if needed.
        int historyBudget = Math.max(0, budget - rewrite.cost(json));
        AuthorizedHistory selected;
        while (true) {
            check(deadline, cancellation);
            selected = history.loadAuthorizedHistory(round, maxMessages, historyBudget);
            json = rewrite.input(question, mode, selected, List.of(), List.of());
            if (rewrite.cost(json) <= budget) break;
            if (historyBudget == 0) return null;
            historyBudget /= 2;
        }
        List<KnowledgeSummary> knowledge = new ArrayList<>();
        List<ToolSummary> directory = new ArrayList<>();
        for (KnowledgeSummary kb : initial.knowledge()) {
            knowledge.add(kb);
            var candidate = rewrite.input(question, mode, selected, knowledge, directory);
            if (rewrite.cost(candidate) > budget) { knowledge.removeLast(); break; }
            json = candidate;
        }
        for (EligibleTool tool : initial.tools()) {
            directory.add(tool.summary());
            var candidate = rewrite.input(question, mode, selected, knowledge, directory);
            if (rewrite.cost(candidate) > budget) { directory.removeLast(); break; }
            json = candidate;
        }
        check(deadline, cancellation);
        return new Input(json, selected, output);
    }

    private static void requireUnplanned(Snapshot snapshot) {
        var row = snapshot.state().message();
        // The two existing columns are the durable commit fence. Do not replay a paid call or infer lost routing flags.
        if (row.getIntentType() != null || row.getRewrittenQuestion() != null) throw exception(SESSION_REVISION_CONFLICT);
    }

    private Snapshot verify(Round round, Snapshot initial, AuthorizedHistory selected, AiIntentPlan committed,
                            boolean lock, Instant deadline, BooleanSupplier cancellation) {
        check(deadline, cancellation);
        Snapshot current = snapshot(round, lock, deadline, cancellation);
        if (!initial.state().agent().equals(current.state().agent()) || !initial.model().equals(current.model())
                || !initial.providerRevision().equals(current.providerRevision()) || !initial.mode().equals(current.mode())
                || !initial.state().scope().equals(current.state().scope()) || !initial.state().question().equals(current.state().question())
                || !Objects.equals(initial.state().message().getParentMessageId(), current.state().message().getParentMessageId())
                || initial.state().hasPriorTurns() != current.state().hasPriorTurns()
                || !initial.knowledge().equals(current.knowledge()) || !initial.tools().equals(current.tools()))
            throw exception(SESSION_REVISION_CONFLICT);
        if (committed == null) requireUnplanned(current);
        else if (!Objects.equals(current.state().message().getIntentType(), committed.intentType().name())
                || !Objects.equals(current.state().message().getRewrittenQuestion(), committed.rewrittenQuestion()))
            throw exception(SESSION_REVISION_CONFLICT);
        evidence.recheckDependencies(round, initial.state().scope());
        if (selected != null) evidence.recheckHistory(round, selected);
        check(deadline, cancellation);
        return current;
    }

    private void persist(Round round, Snapshot initial, AuthorizedHistory selected, AiIntentPlan plan,
                         Instant deadline, BooleanSupplier cancellation) {
        access.transaction(() -> {
            var locked = verify(round, initial, selected, null, true, deadline, cancellation);
            check(deadline, cancellation);
            if (messages.update(null, messages.workerExact(locked.state().message()).isNull("intent_type").isNull("rewritten_question")
                    .set("intent_type", plan.intentType().name()).set("rewritten_question", plan.rewrittenQuestion())
                    .set("updater", locked.state().actor().getUserId().toString()).set("update_time", LocalDateTime.now())) != 1)
                throw exception(SESSION_REVISION_CONFLICT);
            verify(round, initial, selected, plan, false, deadline, cancellation);
            return null;
        });
        verify(round, initial, selected, plan, false, deadline, cancellation);
    }

    private static AiIntentPlan.Usage usage(ChatResponse response) {
        if (response == null || response.getMetadata() == null || response.getMetadata().getUsage() == null) return null;
        var usage = response.getMetadata().getUsage();
        // EmptyUsage/default metadata is not proof of any actual counts.
        if (usage.getNativeUsage() == null || usage instanceof org.springframework.ai.chat.metadata.EmptyUsage) return null;
        Long input = count(usage.getPromptTokens()), output = count(usage.getCompletionTokens()), total = count(usage.getTotalTokens());
        return input == null && output == null && total == null ? null : new AiIntentPlan.Usage(input, output, total);
    }
    private static Long count(Integer count) { return count == null || count < 0 ? null : count.longValue(); }
    private static void check(Instant deadline, BooleanSupplier cancellation) {
        if (Thread.currentThread().isInterrupted() || cancellation.getAsBoolean() || !Instant.now().isBefore(deadline))
            throw new CancellationException("Planning stopped or expired");
    }
}
