package cn.iocoder.yudao.module.ai1.framework.ai.core.ragflow;

import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;

/**
 * RAGFlow 1.0 文档解析与单文档检索客户端。仅供已授权的服务端调用者使用；不注册 Bean、不启动任务。
 * 引擎对象引用不是业务授权。调用者负责决定原件、数据集、模型处理权限和并发提交互斥。
 */
public final class RagFlowDocumentClient {

    private static final String DATASET_PATH = "/api/v1/datasets/{datasetId}";
    private static final Pattern OBJECT_ID = Pattern.compile("[A-Za-z0-9_-]{1,128}");
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY, DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private final WebClient client;
    private final Duration timeout;
    private final int maxUploadBytes;

    /** 地址由服务端配置提供，仅接受 HTTPS origin；所有体积和时间限制必须显式传入。 */
    public RagFlowDocumentClient(URI origin, String bearerToken, Duration timeout, int maxUploadBytes,
                                 int maxResponseBytes) {
        if (origin == null || !"https".equalsIgnoreCase(origin.getScheme()) || origin.getHost() == null
                || origin.getRawUserInfo() != null || origin.getRawQuery() != null || origin.getRawFragment() != null
                || !(origin.getRawPath().isEmpty() || "/".equals(origin.getRawPath()))) {
            throw new IllegalArgumentException("RAGFlow requires a configured HTTPS origin");
        }
        if (bearerToken == null || bearerToken.isEmpty() || !bearerToken.chars().allMatch(c -> c > 32 && c < 127)) {
            throw new IllegalArgumentException("Invalid RAGFlow credential");
        }
        if (timeout == null || timeout.isZero() || timeout.isNegative() || maxUploadBytes <= 0 || maxResponseBytes <= 0) {
            throw new IllegalArgumentException("Invalid RAGFlow client limits");
        }
        this.timeout = timeout;
        this.maxUploadBytes = maxUploadBytes;
        this.client = WebClient.builder().baseUrl(origin.resolve("/").toASCIIString())
                .clientConnector(new ReactorClientHttpConnector(HttpClient.create().disableRetry(true).followRedirect(false)))
                .defaultHeaders(headers -> headers.setBearerAuth(bearerToken))
                .codecs(codecs -> codecs.defaultCodecs().maxInMemorySize(maxResponseBytes)).build();
    }

    /** 上传一个已授权版本；超时、空回执或错绑均不能据此重新上传。 */
    public Reply<DocumentRef> upload(String datasetId, String filename, byte[] content) {
        requireId(datasetId);
        if (filename == null || filename.isBlank() || filename.length() > 255 || filename.equals(".")
                || filename.equals("..") || filename.chars().anyMatch(c -> Character.isISOControl(c)
                || c == '/' || c == '\\' || c == '"')) {
            throw new IllegalArgumentException("Invalid document filename");
        }
        if (content == null || content.length == 0 || content.length > maxUploadBytes) {
            throw new IllegalArgumentException("Invalid document size");
        }
        MultipartBodyBuilder form = new MultipartBodyBuilder();
        form.part("file", content).filename(filename).contentType(MediaType.APPLICATION_OCTET_STREAM);
        Reply<JsonNode> reply = exchange(client.post().uri(DATASET_PATH + "/documents?type=local", datasetId)
                .contentType(MediaType.MULTIPART_FORM_DATA).bodyValue(form.build()), true);
        JsonNode doc = onlyDocument(reply.value(), reply.receipt(), true);
        String id = text(doc.path("id"));
        if (!datasetId.equals(text(doc.path("dataset_id"))) || id == null || !OBJECT_ID.matcher(id).matches()) {
            throw unconfirmed(reply.receipt(), true);
        }
        return new Reply<>(reply.receipt(), new DocumentRef(datasetId, id));
    }

    /** 按 ID 回读并核对库归属后才提交；返回只代表受理，不代表分块就绪。 */
    public ParseSubmission submitParse(DocumentRef ref) {
        Reply<ParseStatus> before = readParseStatus(ref);
        if (before.value().state() != ParseState.UNSTART) {
            throw new ProtocolException("Document not in confirmed unstarted state; parse not submitted",
                    before.receipt(), false);
        }
        try {
            Receipt accepted = exchange(client.post().uri(DATASET_PATH + "/chunks", ref.datasetId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(Map.of("document_ids", List.of(ref.documentId()))), true).receipt();
            return new ParseSubmission(before, accepted);
        } catch (ProtocolException ex) {
            throw new ProtocolException(ex.reason, ex.receipt(), true, before.receipt());
        }
    }

    /** 单次读取，不等待终态。DONE 是引擎报告的状态，不是检索授权或可用块证明。 */
    public Reply<ParseStatus> readParseStatus(DocumentRef ref) {
        Objects.requireNonNull(ref, "Document reference required");
        Reply<JsonNode> reply = exchange(client.get().uri(DATASET_PATH + "/documents?id={id}", ref.datasetId(),
                ref.documentId()), false);
        JsonNode doc = onlyDocument(reply.value().path("docs"), reply.receipt(), false);
        // 1.0 的 Go handler 与同一版本文档的旧示例使用不同字段；不拼接两套不完整的回包。
        boolean current = doc.has("dataset_id") || doc.has("ingestion_status");
        boolean legacy = doc.has("knowledgebase_id") || doc.has("run");
        if (!ref.documentId().equals(text(doc.path("id"))) || (!current && !legacy)
                || (current && (!ref.datasetId().equals(text(doc.path("dataset_id"))) || !doc.has("ingestion_status")))
                || (legacy && (!ref.datasetId().equals(text(doc.path("knowledgebase_id"))) || !doc.has("run")))) {
            throw unconfirmed(reply.receipt(), false);
        }
        ParseStatus status = current ? ingestionStatus(doc.path("ingestion_status")) : legacyStatus(doc.path("run"));
        if (current && legacy && (status.state() == ParseState.UNKNOWN || status.state() != legacyStatus(doc.path("run")).state())) {
            throw unconfirmed(reply.receipt(), false);
        }
        return new Reply<>(reply.receipt(), status);
    }

    private static ParseStatus ingestionStatus(JsonNode run) {
        String value = text(run);
        ParseState state = switch (value) {
            case "UNSTART" -> ParseState.UNSTART;
            case "CREATED" -> ParseState.CREATED;
            case "SCHEDULED" -> ParseState.SCHEDULE;
            case "RUNNING" -> ParseState.RUNNING;
            case "STOPPING" -> ParseState.STOPPING;
            case "STOPPED" -> ParseState.CANCEL;
            case "COMPLETED" -> ParseState.DONE;
            case "FAILED" -> ParseState.FAIL;
            case null, default -> ParseState.UNKNOWN;
        };
        return new ParseStatus(state, run.getNodeType().name(), state == ParseState.UNKNOWN ? null : value);
    }

    private static ParseStatus legacyStatus(JsonNode run) {
        boolean integer = run.isIntegralNumber();
        String value = integer ? run.toString() : text(run);
        ParseState state = switch (value) {
            case "0", "UNSTART" -> ParseState.UNSTART;
            case "1", "RUNNING" -> ParseState.RUNNING;
            case "2", "CANCEL" -> ParseState.CANCEL;
            case "3", "DONE" -> ParseState.DONE;
            case "4", "FAIL" -> ParseState.FAIL;
            case "5", "SCHEDULE" -> ParseState.SCHEDULE;
            case null, default -> ParseState.UNKNOWN;
        };
        return new ParseStatus(state, run.getNodeType().name(), state == ParseState.UNKNOWN ? null : value);
    }

    /** 读取指定文档的一页分块。仅返回本页中启用且有正文的块 ID；不返回正文、文件名或定位信息。
     * 调用者先核权限和文档版本，再独立判断解析终态、预期块和代次，本回读不授予检索权限。 */
    public Reply<ChunkPage> readChunkPage(DocumentRef ref, int page, int pageSize) {
        Objects.requireNonNull(ref, "Document reference required");
        if (page < 1 || pageSize < 1 || pageSize > 100) {
            throw new IllegalArgumentException("Invalid RAGFlow pagination");
        }
        Reply<JsonNode> reply = exchange(client.get().uri(DATASET_PATH
                + "/documents/{id}/chunks?page={page}&page_size={size}", ref.datasetId(), ref.documentId(),
                page, pageSize), false);
        JsonNode data = reply.value();
        JsonNode doc = data.path("doc");
        JsonNode total = data.path("total");
        JsonNode chunks = data.path("chunks");
        long offset = (page - 1L) * pageSize;
        if (!ref.datasetId().equals(text(doc.path("dataset_id"))) || !ref.documentId().equals(text(doc.path("id")))
                || !chunks.isArray() || chunks.size() > pageSize || !total.isIntegralNumber()
                || !total.canConvertToLong() || total.longValue() < 0
                || (!chunks.isEmpty() && offset + chunks.size() > total.longValue())) {
            throw unconfirmed(reply.receipt(), false);
        }
        var seen = new HashSet<String>();
        var available = new ArrayList<String>();
        for (JsonNode chunk : chunks) {
            String id = text(chunk.path("id"));
            JsonNode enabled = chunk.path("available");
            if (!ref.documentId().equals(text(chunk.path("document_id")))
                    || (chunk.has("dataset_id") && !ref.datasetId().equals(text(chunk.path("dataset_id")))) || id == null
                    || !OBJECT_ID.matcher(id).matches() || (chunk.has("chunk_id") && !id.equals(text(chunk.path("chunk_id"))))
                    || !seen.add(id) || !enabled.isBoolean()) {
                throw unconfirmed(reply.receipt(), false);
            }
            if (enabled.booleanValue()) {
                String content = text(chunk.path("content"));
                if (content == null) {
                    throw unconfirmed(reply.receipt(), false);
                }
                if (!content.isBlank()) {
                    available.add(id);
                }
            }
        }
        return new Reply<>(reply.receipt(), new ChunkPage(ref, page, total.longValue(), available));
    }

    /**
     * 在服务端当前授权的一个文档内检索。先取有效投影，再校验整份回包，最后按实际命中重新授权。
     * 不接受调用方传入的引擎过滤参数；拒绝、超时和协议错误均不退为整库检索或成功的空结果。
     */
    public Reply<RetrievalResult> retrieve(String question, int limit, RetrievalAuthorizer authorizer) {
        if (question == null || question.isBlank() || question.length() > 16_384 || limit < 1 || limit > 100) {
            throw new IllegalArgumentException("Invalid RAGFlow retrieval input");
        }
        Receipt notSent = new Receipt(null, null);
        RetrievalScope scope = requireScope(authorizer, Set.of(), notSent);
        DocumentRef ref = scope.document();
        Reply<JsonNode> reply = exchange(client.post().uri("/api/v1/retrieval")
                .contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of(
                        "question", question, "dataset_ids", List.of(ref.datasetId()),
                        "document_ids", List.of(ref.documentId()), "page", 1, "page_size", limit,
                        "rerank_candidates_count", limit, "use_kg", false, "include_knowledge_compilation", false)), false);
        JsonNode data = reply.value();
        Receipt receipt = reply.receipt();
        JsonNode total = data.path("total");
        JsonNode chunks = data.path("chunks");
        JsonNode aggs = data.path("doc_aggs");
        if (!nonnegativeLong(total) || !chunks.isArray() || chunks.size() > limit || chunks.size() > total.longValue()
                || !aggs.isArray() || aggs.size() != (total.longValue() == 0 ? 0 : 1)
                || (total.longValue() > 0 && chunks.isEmpty())) {
            throw unconfirmed(receipt, false);
        }
        // 聚合覆盖所有候选，不一定等于本页命中数。不把文档名、计数或原始响应返回给上层。
        for (JsonNode agg : aggs) {
            JsonNode count = agg.path("count");
            if (!ref.documentId().equals(text(agg.path("doc_id"))) || !matchesIfPresent(agg, "document_id", ref.documentId())
                    || !matchesIfPresent(agg, "dataset_id", ref.datasetId()) || !matchesIfPresent(agg, "kb_id", ref.datasetId())
                    || !matchesIfPresent(agg, "knowledgebase_id", ref.datasetId())
                    || !nonnegativeLong(count) || count.longValue() != total.longValue()) {
                throw unconfirmed(receipt, false);
            }
        }
        var ids = new HashSet<String>();
        var hits = new ArrayList<RetrievalHit>(chunks.size());
        for (JsonNode chunk : chunks) {
            String id = text(chunk.path("id"));
            String content = text(chunk.path("content"));
            if (id == null || !OBJECT_ID.matcher(id).matches() || !ids.add(id) || content == null || content.isBlank()
                    || !ref.datasetId().equals(text(chunk.path("dataset_id"))) || !ref.documentId().equals(text(chunk.path("document_id")))
                    || !matchesIfPresent(chunk, "chunk_id", id) || !matchesIfPresent(chunk, "kb_id", ref.datasetId())
                    || !matchesIfPresent(chunk, "knowledgebase_id", ref.datasetId()) || !matchesIfPresent(chunk, "doc_id", ref.documentId())) {
                throw unconfirmed(receipt, false);
            }
            hits.add(new RetrievalHit(id, content));
        }
        // 即便零命中也重读；失效、切换身份/企业/版本/代次或不能证明全部块有权时，整批丢弃。
        RetrievalResult result = new RetrievalResult(scope, ids, hits, receipt);
        result.requireCurrent(authorizer);
        return new Reply<>(receipt, result);
    }

    private static boolean matchesIfPresent(JsonNode node, String field, String expected) {
        return !node.has(field) || expected.equals(text(node.path(field)));
    }

    private static boolean nonnegativeLong(JsonNode value) {
        return value.isIntegralNumber() && value.canConvertToLong() && value.longValue() >= 0;
    }

    private static RetrievalScope requireScope(RetrievalAuthorizer authorizer, Set<String> ids, Receipt receipt) {
        if (authorizer != null) {
            try {
                RetrievalScope current = authorizer.resolveCurrent(ids);
                if (current != null) {
                    return current;
                }
            } catch (RuntimeException ignored) {
                // 权限源异常可能带身份或查询明细；对外只保留通用拒绝和实际观察到的回执。
            }
        }
        throw new ProtocolException("Retrieval not authorized", receipt, false);
    }

    private Reply<JsonNode> exchange(WebClient.RequestHeadersSpec<?> request, boolean mutation) {
        // 总超时可能发生在收到响应头之后，只保留本次调用确实观察到的两个数值。
        AtomicReference<Receipt> observed = new AtomicReference<>(new Receipt(null, null));
        try {
            return request.exchangeToMono(response -> {
                int http = response.statusCode().value();
                observed.set(new Receipt(http, null));
                if (!response.statusCode().is2xxSuccessful()) {
                    return Mono.error(new ProtocolException("HTTP request unsuccessful", observed.get(), mutation));
                }
                return response.bodyToMono(byte[].class).switchIfEmpty(Mono.error(unconfirmed(observed.get(), mutation))).map(bytes -> {
                    JsonNode envelope = JSON.readTree(bytes);
                    JsonNode code = envelope.path("code");
                    if (!code.isIntegralNumber() || !code.canConvertToInt()) {
                        throw unconfirmed(observed.get(), mutation);
                    }
                    Receipt receipt = new Receipt(http, code.intValue());
                    observed.set(receipt);
                    if (code.intValue() != 0) {
                        throw new ProtocolException("Business request unsuccessful", receipt, mutation);
                    }
                    return new Reply<>(receipt, envelope.path("data"));
                });
            }).timeout(timeout).block();
        } catch (ProtocolException ex) {
            // 重建异常，不向调用方传递响应式框架可能附加的检查点。
            throw new ProtocolException(ex.reason, ex.receipt(), mutation);
        } catch (RuntimeException ex) {
            // HTTP/JSON 异常可能携带 URI、原始报文或头字段；不向上游传递原异常。
            throw unconfirmed(observed.get(), mutation);
        }
    }

    private static JsonNode onlyDocument(JsonNode docs, Receipt receipt, boolean mutation) {
        if (!docs.isArray() || docs.size() != 1 || !docs.get(0).isObject()) {
            throw unconfirmed(receipt, mutation);
        }
        return docs.get(0);
    }

    private static String text(JsonNode node) {
        return node.isString() ? node.stringValue() : null;
    }

    private static void requireId(String id) {
        if (id == null || !OBJECT_ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Invalid RAGFlow object ID");
        }
    }

    private static ProtocolException unconfirmed(Receipt receipt, boolean mutation) {
        return new ProtocolException("No verifiable result", receipt, mutation);
    }

    /** 未收到 HTTP 状态、未读取到有效业务码时分别为 null，不以默认 200/0 补全。 */
    public record Receipt(Integer httpStatus, Integer businessCode) {}

    public record Reply<T>(Receipt receipt, T value) {}

    /**
     * 由可信业务端绑定当前请求实现：每次重新读取主体、企业、共享、有效版本和投影；
     * 指定的每个块均须对该投影可用。空集合只免除逐块核对，不免除文档授权。拒绝或未知返回 null。
     */
    @FunctionalInterface
    public interface RetrievalAuthorizer {
        RetrievalScope resolveCurrent(Set<String> candidateChunkIds);
    }

    /** 服务端当前业务授权快照；不是引擎赋予的权限，也不是发给引擎的查询参数。 */
    public record RetrievalScope(DocumentRef document, String memberKey, String enterpriseKey, String versionKey,
                                 String generationKey, String aclRevision) {
        public RetrievalScope {
            Objects.requireNonNull(document, "Document reference required");
            if (memberKey == null || memberKey.isBlank() || enterpriseKey == null || enterpriseKey.isBlank()
                    || versionKey == null || versionKey.isBlank() || generationKey == null || generationKey.isBlank()
                    || aclRevision == null || aclRevision.isBlank()) {
                throw new IllegalArgumentException("Incomplete retrieval scope");
            }
        }
    }

    /** 块引用与原文，不返回引擎的高亮 HTML、文件名或未经解释的坐标。 */
    public record RetrievalHit(String chunkId, String content) {
        @Override
        public String toString() {
            return "RetrievalHit[content omitted]";
        }
    }

    /** 不直接暴露正文。每次消费此结果（如组装模型输入）必须使用当前请求的可信授权源。 */
    public static final class RetrievalResult {
        private final RetrievalScope scope;
        private final Set<String> ids;
        private final List<RetrievalHit> hits;
        private final Receipt receipt;

        private RetrievalResult(RetrievalScope scope, Set<String> ids, List<RetrievalHit> hits, Receipt receipt) {
            this.scope = scope;
            this.ids = Set.copyOf(ids);
            this.hits = List.copyOf(hits);
            this.receipt = receipt;
        }

        /** 只在使用时调用；不可将本次放行的明文列表作为未来请求的缓存。 */
        public AuthorizedHits readAuthorizedHits(RetrievalAuthorizer authorizer) {
            requireCurrent(authorizer);
            return new AuthorizedHits(scope, hits);
        }

        private void requireCurrent(RetrievalAuthorizer authorizer) {
            if (!scope.equals(requireScope(authorizer, ids, receipt))) {
                throw new ProtocolException("Retrieval authorization changed", receipt, false);
            }
        }

        @Override
        public String toString() {
            return "RetrievalResult[scope and hits omitted]";
        }
    }

    /** 本次消费的版本、代次、库/文档与块构成引用；授权不会随明文结果延续。 */
    public record AuthorizedHits(RetrievalScope scope, List<RetrievalHit> hits) {
        public AuthorizedHits {
            hits = List.copyOf(hits);
        }

        @Override
        public String toString() {
            return "AuthorizedHits[scope and hits omitted]";
        }
    }

    /** total 是引擎的总数，不是本页可用块数。 */
    public record ChunkPage(DocumentRef document, int page, long total, List<String> availableChunkIds) {
        public ChunkPage {
            availableChunkIds = List.copyOf(availableChunkIds);
        }
    }

    /** 前置 GET 与解析 POST 是两次独立的请求，各自保留回执。 */
    public record ParseSubmission(Reply<ParseStatus> precheck, Receipt accepted) {}

    public record DocumentRef(String datasetId, String documentId) {
        public DocumentRef {
            requireId(datasetId);
            requireId(documentId);
        }
    }

    public enum ParseState { UNSTART, SCHEDULE, RUNNING, CANCEL, FAIL, DONE, UNKNOWN, CREATED, STOPPING }

    /** 保留已识别的原始值及 JSON 类型；未知值不回显外部任意文本。 */
    public record ParseStatus(ParseState state, String wireType, String recognizedValue) {}

    public static final class ProtocolException extends IllegalStateException {
        private final String reason;
        private final Receipt receipt;
        private final Receipt precheckReceipt;

        private ProtocolException(String reason, Receipt receipt, boolean mutation) {
            this(reason, receipt, mutation, null);
        }

        private ProtocolException(String reason, Receipt receipt, boolean mutation, Receipt precheckReceipt) {
            super(reason + (mutation ? "; reconcile before any resubmission" : ""));
            this.reason = reason;
            this.receipt = receipt;
            this.precheckReceipt = precheckReceipt;
        }

        public Receipt receipt() {
            return receipt;
        }

        /** 仅当解析 POST 出错且已有成功的前置 GET 时提供。 */
        public Receipt precheckReceipt() {
            return precheckReceipt;
        }
    }
}
