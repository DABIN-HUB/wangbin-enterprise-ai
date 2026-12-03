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
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;

/**
 * RAGFlow 1.0 内置解析客户端。仅供已授权的服务端调用者使用；不注册 Bean、不启动任务。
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
        if (!ref.documentId().equals(text(doc.path("id")))
                || !ref.datasetId().equals(text(doc.path("knowledgebase_id")))) {
            throw unconfirmed(reply.receipt(), false);
        }
        JsonNode run = doc.path("run");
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
        return new Reply<>(reply.receipt(), new ParseStatus(state, run.getNodeType().name(),
                state == ParseState.UNKNOWN ? null : value));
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

    /** 前置 GET 与解析 POST 是两次独立的请求，各自保留回执。 */
    public record ParseSubmission(Reply<ParseStatus> precheck, Receipt accepted) {}

    public record DocumentRef(String datasetId, String documentId) {
        public DocumentRef {
            requireId(datasetId);
            requireId(documentId);
        }
    }

    public enum ParseState { UNSTART, SCHEDULE, RUNNING, CANCEL, FAIL, DONE, UNKNOWN }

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
