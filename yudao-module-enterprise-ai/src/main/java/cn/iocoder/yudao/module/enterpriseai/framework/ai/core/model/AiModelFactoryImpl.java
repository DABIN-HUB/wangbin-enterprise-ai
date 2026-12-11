package cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model;

import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.model.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.agent.AiAgentDO;
import cn.iocoder.yudao.module.enterpriseai.enums.permission.AiAgentActionEnum;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.model.*;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.openai.client.OpenAIClientImpl;
import com.openai.core.ClientOptions;
import com.openai.core.LogLevel;
import com.openai.core.RequestOptions;
import com.openai.core.http.HttpClient;
import com.openai.core.http.HttpRequest;
import com.openai.core.http.HttpResponse;
import com.openai.errors.OpenAIIoException;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.ProxySelector;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model.AiModelProviderSettings.*;

/** Internal factory. T06 resolves an authorized persisted model for each invocation; no client cache. */
@Component("enterpriseAiModelFactory")
public class AiModelFactoryImpl {
    private static final Duration TIMEOUT = Duration.ofSeconds(120);
    @Resource private AiAccessPolicyService accessPolicy;
    @Resource private AiModelMapper modelMapper;
    @Resource private AiModelProviderMapper providerMapper;
    @Resource private AiModelProviderSettings settings;

    // Only the connection pool is shared; neither credentials nor provider/model configuration are cached.
    private final java.net.http.HttpClient http = java.net.http.HttpClient.newBuilder()
            .proxy(ProxySelector.of(null)).followRedirects(Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(10)).build();
    private final ScheduledThreadPoolExecutor deadlines = new ScheduledThreadPoolExecutor(1, runnable -> {
        Thread thread = new Thread(runnable, "enterprise-ai-model-deadline");
        thread.setDaemon(true);
        return thread;
    });

    private final ThreadPoolExecutor streamHandlers = new ThreadPoolExecutor(0, 32, 60, TimeUnit.SECONDS,
            new SynchronousQueue<>(), runnable -> {
                Thread thread = new Thread(runnable, "enterprise-ai-model-stream");
                thread.setDaemon(true);
                return thread;
            });

    { deadlines.setRemoveOnCancelPolicy(true); }

    /** Resolve only a persisted and currently authorized assistant binding. No arbitrary model-ID factory entry point. */
    public ChatModel getChatModel(AiAccessContext context, Long agentId, boolean requireStreaming, boolean requireTools) {
        return createChatModel(context, agentId, requireStreaming, requireTools, null);
    }

    /** Runtime-relevant, credential-free model signature shared with the T22 pre/post-call checks. */
    public record ModelIdentity(Long id, Long providerId, String model, String platform, Integer type, Integer status,
                                Double temperature, Integer maxTokens, Integer contextLimit, List<String> modalities,
                                Boolean streaming, Boolean tools, Long revision) {
        public static ModelIdentity of(AiModelDO model) {
            return new ModelIdentity(model.getId(), model.getProviderId(), model.getModel(), model.getPlatform(),
                    model.getType(), model.getStatus(), model.getTemperature(), model.getMaxTokens(), model.getContextTokenLimit(),
                    model.getInputModalities() == null ? List.of() : List.copyOf(model.getInputModalities()),
                    model.getSupportsStreaming(), model.getSupportsTools(), model.getRevision());
        }
    }
    private record Planning(Long agentRevision, ModelIdentity model, Long providerRevision, int output, boolean answer,
                            java.time.Instant deadline, java.util.function.BooleanSupplier cancellation) {
        void check() {
            if (Thread.currentThread().isInterrupted() || cancellation.getAsBoolean() || !java.time.Instant.now().isBefore(deadline))
                throw new CancellationException("Planning stopped or expired");
        }
    }
    /** One synchronous, text-only planning call using the same currently persisted assistant/model/provider. */
    public ChatModel getPlanningChatModel(AiAccessContext context, Long agentId, Long expectedAgentRevision,
                                          ModelIdentity expectedModel, Long expectedProviderRevision, int outputTokens,
                                          java.time.Instant deadline, java.util.function.BooleanSupplier cancellation) {
        if (expectedAgentRevision == null || expectedModel == null || expectedProviderRevision == null
                || outputTokens < 1 || outputTokens > 1024 || deadline == null || cancellation == null)
            throw exception(MODEL_CONFIG_INVALID);
        return createChatModel(context, agentId, false, false,
                new Planning(expectedAgentRevision, expectedModel, expectedProviderRevision, outputTokens, false, deadline, cancellation));
    }

    public ChatModel getAnswerChatModel(AiAccessContext context, Long agentId, Long expectedAgentRevision,
                                        ModelIdentity expectedModel, Long expectedProviderRevision, int outputTokens,
                                        java.time.Instant deadline, java.util.function.BooleanSupplier cancellation) {
        if (expectedAgentRevision == null || expectedModel == null || expectedProviderRevision == null
                || outputTokens < 1 || outputTokens > 32768 || deadline == null || cancellation == null)
            throw exception(MODEL_CONFIG_INVALID);
        return createChatModel(context, agentId, false, false,
                new Planning(expectedAgentRevision, expectedModel, expectedProviderRevision, outputTokens, true, deadline, cancellation));
    }

    private ChatModel createChatModel(AiAccessContext context, Long agentId, boolean requireStreaming, boolean requireTools,
                                      Planning planning) {
        if (planning != null) planning.check();
        if (context == null || agentId == null || agentId <= 0) throw exception(RESOURCE_ACCESS_DENIED);
        AiAccessContext fresh = accessPolicy.context(context.getUserId());
        if (!Objects.equals(context.getTenantId(), fresh.getTenantId())) throw exception(RESOURCE_ACCESS_DENIED);
        accessPolicy.requireFunction(fresh, AGENT_USE);
        accessPolicy.requireFunction(fresh, SESSION_USE);
        AiAgentDO agent = accessPolicy.requireAgent(fresh, agentId, AiAgentActionEnum.USE);
        if (planning != null && !Objects.equals(agent.getRevision(), planning.agentRevision()))
            throw exception(SESSION_REVISION_CONFLICT);
        Long tenantId = fresh.getTenantId();
        if (agent.getModelId() == null || agent.getProviderId() == null) throw exception(CONFIG_NOT_EXISTS);
        try {
            AiModelDO model = modelMapper.selectOne(new QueryWrapper<AiModelDO>().eq("tenant_id", tenantId)
                    .eq("id", agent.getModelId()).eq("provider_id", agent.getProviderId()).eq("status", 0).eq("type", 1));
            if (model == null || !Objects.equals(model.getProviderId(), agent.getProviderId()) || !PLATFORM.equals(model.getPlatform())
                    || model.getModel() == null || model.getModel().isBlank()) throw exception(CONFIG_NOT_EXISTS);
            List<String> modalities = model.getInputModalities();
            if (modalities == null || !modalities.contains("TEXT")
                    || (requireStreaming && !Boolean.TRUE.equals(model.getSupportsStreaming()))
                    || (requireTools && (!Boolean.TRUE.equals(model.getSupportsTools()) || !Boolean.TRUE.equals(agent.getToolEnabled())))) {
                throw exception(MODEL_CAPABILITY_NOT_SUPPORTED);
            }
            AiModelProviderDO provider = providerMapper.selectRuntimeProvider(tenantId, model.getProviderId());
            if (provider == null || !Objects.equals(provider.getTenantId(), tenantId) || !Objects.equals(provider.getStatus(), 0)
                    || provider.getRevision() == null || !PLATFORM.equals(provider.getPlatform())) throw exception(CONFIG_NOT_EXISTS);
            if (planning != null && (!planning.model().equals(ModelIdentity.of(model))
                    || !Objects.equals(provider.getRevision(), planning.providerRevision())))
                throw exception(SESSION_REVISION_CONFLICT);
            String baseUrl = settings.requireAllowedUrl(provider.getUrl());
            validateKey(provider.getApiKey());
            Map<String, String> headers = validateHeaders(provider.getHeaders());
            Double temperature = model.getTemperature();
            Integer maxTokens = model.getMaxTokens();
            Integer contextTokenLimit = model.getContextTokenLimit();
            if ((temperature != null && (!Double.isFinite(temperature) || temperature < 0 || temperature > 2))
                    || (contextTokenLimit != null && contextTokenLimit <= 0)
                    || (maxTokens != null && (maxTokens <= 0 || (contextTokenLimit != null && maxTokens > contextTokenLimit)))) {
                throw exception(MODEL_CONFIG_INVALID);
            }
            if (planning != null && (maxTokens != null && planning.output() > maxTokens
                    || agent.getMaxTokens() != null && planning.output() > agent.getMaxTokens()
                    || contextTokenLimit != null && planning.output() >= contextTokenLimit)) throw exception(MODEL_CONFIG_INVALID);
            OpenAiChatOptions options = planning == null ? OpenAiChatOptions.builder().model(model.getModel())
                    .temperature(temperature).maxTokens(maxTokens).build()
                    : OpenAiChatOptions.builder().model(model.getModel()).temperature(planning.answer() ? (agent.getTemperature() != null ? agent.getTemperature() : temperature) : 0.0).maxTokens(planning.output())
                            .n(1).toolCallbacks(List.of()).maxRetries(0).streamUsage(planning.answer())
                            .replayReasoningContent(false).build();
            // Supplying both clients prevents the SDK from constructing its default redirect-following transport.
            ClientOptions clientOptions = ClientOptions.builder().baseUrl(baseUrl).apiKey(provider.getApiKey())
                    .timeout(TIMEOUT).maxRetries(0).logLevel(LogLevel.OFF).disableTelemetry(true)
                    .streamHandlerExecutor(streamHandlers)
                    .httpClient(new ChatTransport(URI.create(baseUrl + "/chat/completions"), provider.getApiKey(), headers, planning))
                    .build();
            OpenAIClientImpl client = new OpenAIClientImpl(clientOptions);
            ChatModel delegate = OpenAiChatModel.builder().options(options).openAiClient(client)
                    .openAiClientAsync(client.async()).build();
            return new ChatModel() {
                @Override public ChatOptions getOptions() { return options; }
                @Override public ChatResponse call(Prompt prompt) {
                    if (planning != null) planning.check();
                    try { return delegate.call(fixedPrompt(prompt)); }
                    catch (RuntimeException ex) { throw exception(MODEL_CALL_FAILED); }
                }
                @Override public Flux<ChatResponse> stream(Prompt prompt) {
                    if (planning != null && !planning.answer() || !Boolean.TRUE.equals(model.getSupportsStreaming())) {
                        return Flux.error(exception(MODEL_CAPABILITY_NOT_SUPPORTED));
                    }
                    return Flux.defer(() -> delegate.stream(fixedPrompt(prompt)))
                            .onErrorMap(ex -> exception(MODEL_CALL_FAILED));
                }
                private Prompt fixedPrompt(Prompt prompt) {
                    // T06 accepts persisted model/options only; T16/T24 will explicitly resolve safe overrides and tool callbacks.
                    return new Prompt(prompt.getInstructions(), options);
                }
            };
        } catch (ServiceException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw exception(CONFIG_NOT_EXISTS);
        }
    }

    @PreDestroy
    public void close() {
        http.shutdownNow();
        streamHandlers.shutdownNow();
        deadlines.shutdownNow();
    }

    /** SDK transport exclusively for a single approved chat-completions URL. Never exposed as an HTTP tool. */
    private final class ChatTransport implements HttpClient {
        private final URI target;
        private final String key;
        private final Map<String, String> headers;
        private final Planning planning;
        private final java.util.concurrent.atomic.AtomicBoolean sent = new java.util.concurrent.atomic.AtomicBoolean();

        private ChatTransport(URI target, String key, Map<String, String> headers, Planning planning) {
            this.target = target;
            this.key = key;
            this.headers = headers;
            this.planning = planning;
        }

        private Duration timeout() {
            if (planning == null) return TIMEOUT;
            planning.check();
            Duration remaining = Duration.between(java.time.Instant.now(), planning.deadline());
            if (remaining.isZero() || remaining.isNegative()) throw failure();
            return remaining.compareTo(TIMEOUT) < 0 ? remaining : TIMEOUT;
        }

        private java.net.http.HttpRequest request(HttpRequest sdkRequest, Duration timeout) {
            if (!"POST".equals(sdkRequest.method().name()) || !target.equals(URI.create(sdkRequest.url()))
                    || sdkRequest.body() == null) throw failure();
            // Credentials and allowed headers come only from the persisted provider, not SDK runtime options.
            var request = java.net.http.HttpRequest.newBuilder(target).timeout(timeout)
                    .header("Authorization", "Bearer " + key).header("Content-Type", "application/json")
                    .POST(BodyPublishers.ofInputStream(sdkRequest.body()::content));
            headers.forEach(request::header);
            return request.build();
        }

        @Override public HttpResponse execute(HttpRequest sdkRequest, RequestOptions ignored) {
            var future = executeAsync(sdkRequest, ignored);
            try { return future.get(); }
            catch (InterruptedException ex) {
                future.cancel(true);
                Thread.currentThread().interrupt();
                throw failure();
            } catch (ExecutionException | RuntimeException ex) { throw failure(); }
        }

        @Override public CompletableFuture<HttpResponse> executeAsync(HttpRequest sdkRequest, RequestOptions ignored) {
            CompletableFuture<HttpResponse> result = new CompletableFuture<>();
            final CompletableFuture<java.net.http.HttpResponse<InputStream>> pending;
            final long start = System.nanoTime();
            final Duration limit;
            try {
                if (planning != null && !sent.compareAndSet(false, true)) throw failure();
                limit = timeout();
                pending = http.sendAsync(request(sdkRequest, limit), BodyHandlers.ofInputStream());
            }
            catch (RuntimeException ex) {
                if (sdkRequest.body() != null) sdkRequest.body().close();
                return CompletableFuture.failedFuture(failure());
            }
            result.whenComplete((response, error) -> { if (result.isCancelled()) pending.cancel(true); });
            pending.whenComplete((response, error) -> {
                try {
                    sdkRequest.body().close();
                    if (error != null || response == null) throw failure();
                    if (response.statusCode() < 200 || response.statusCode() >= 300) {
                        closeBody(response.body());
                        throw failure();
                    }
                    // JDK request timeout does not cover a streaming response body after the headers arrive.
                    long remaining = limit.toNanos() - (System.nanoTime() - start);
                    if (remaining <= 0) {
                        closeBody(response.body());
                        throw failure();
                    }
                    ScheduledFuture<?> deadline = deadlines.schedule(() -> closeBody(response.body()), remaining, TimeUnit.NANOSECONDS);
                    InputStream body = planning == null ? response.body() : boundedPlanningBody(response.body());
                    HttpResponse wrapped = new HttpResponse() {
                        @Override public int statusCode() { return response.statusCode(); }
                        @Override public com.openai.core.http.Headers headers() {
                            return com.openai.core.http.Headers.builder().putAll(response.headers().map()).build();
                        }
                        @Override public InputStream body() { return body; }
                        @Override public void close() { deadline.cancel(false); closeBody(response.body()); }
                    };
                    if (!result.complete(wrapped)) wrapped.close();
                } catch (RuntimeException ex) {
                    if (response != null) closeBody(response.body());
                    result.completeExceptionally(failure());
                }
            });
            return result;
        }

        private InputStream boundedPlanningBody(InputStream body) {
            // Bound the entire provider response, including envelope/reasoning, before SDK deserialization.
            return new java.io.FilterInputStream(body) {
                private int remaining = planning.answer() ? 2 * 1024 * 1024 : 262144;
                private void count(int n) throws IOException {
                    if (n > 0 && (remaining -= n) < 0) {
                        closeBody(body);
                        throw new IOException("Planning response too large");
                    }
                }
                @Override public int read() throws IOException {
                    if (remaining < 0) throw new IOException("Planning response too large");
                    int value = super.read(); if (value >= 0) count(1); return value;
                }
                @Override public int read(byte[] bytes, int offset, int length) throws IOException {
                    if (remaining < 0) throw new IOException("Planning response too large");
                    int n = super.read(bytes, offset, Math.min(length, remaining + 1)); count(n); return n;
                }
                @Override public long skip(long n) throws IOException {
                    if (remaining < 0) throw new IOException("Planning response too large");
                    long skipped = super.skip(Math.min(n, remaining + 1L)); count((int) skipped); return skipped;
                }
            };
        }

        private void closeBody(InputStream body) {
            if (body != null) try { body.close(); } catch (IOException ignored) { /* No remote details in logs. */ }
        }

        private OpenAIIoException failure() { return new OpenAIIoException("Model request failed", null); }
        @Override public void close() { /* The factory owns the shared HTTP client. */ }
    }
}
