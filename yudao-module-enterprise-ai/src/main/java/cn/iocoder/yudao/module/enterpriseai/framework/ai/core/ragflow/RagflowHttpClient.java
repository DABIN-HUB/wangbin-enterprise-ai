package cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow;

import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.dto.*;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowParserConfigService;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.DeserializationFeature;
import java.io.*;
import java.math.BigDecimal;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import static cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowApiVersion.*;
import static cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowClientException.Kind.*;

/** Fixed v1.1.0 REST contract. No generic proxy, remote discovery, retries or legacy method fallback. */
@Component("enterpriseAiRagflowHttpClient")
public class RagflowHttpClient implements RagflowClient {
    private static final int JSON_MAX = 8 * 1024 * 1024;
    private static final long FILE_MAX = 128L * 1024 * 1024;
    private final JsonMapper json = JsonMapper.builder().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY).build();
    @Resource private RagflowSettings settings;
    private final ScheduledThreadPoolExecutor deadlines = new ScheduledThreadPoolExecutor(2, r -> {
        Thread t = new Thread(r, "enterprise-ai-ragflow-deadline"); t.setDaemon(true); return t;
    });
    { deadlines.setRemoveOnCancelPolicy(true); }
    @PreDestroy public void close() { deadlines.shutdownNow(); }

    private interface Reader<T> { T read(HttpResponse<InputStream> response) throws IOException; }
    private <T> T exchange(RagflowConnection c, String method, String path, String type, HttpRequest.BodyPublisher body,
                           boolean write, Reader<T> reader) {
        if (c == null || c.tenantId() == null || c.configId() == null || c.revision() == null || !VERSION.equals(c.apiVersion())) throw error(INVALID_REQUEST, false);
        RagflowSettings.validateKey(c.apiKey());
        RagflowSettings.validateTimeouts(c.connectTimeoutMs(), c.readTimeoutMs());
        String base = settings.requireAllowedUrl(c.baseUrl());
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + "/api/v1" + path))
                .header("Authorization", "Bearer " + c.apiKey()).timeout(Duration.ofMillis(c.readTimeoutMs()));
        if (type != null) builder.header("Content-Type", type);
        HttpRequest req = builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : body).build();
        HttpClient http = HttpClient.newBuilder().proxy(ProxySelector.of(null)).followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(Duration.ofMillis(c.connectTimeoutMs())).build();
        AtomicBoolean expired = new AtomicBoolean();
        long start = System.nanoTime();
        CompletableFuture<HttpResponse<InputStream>> pending = null;
        ScheduledFuture<?> timer = null;
        try {
            pending = http.sendAsync(req, HttpResponse.BodyHandlers.ofInputStream());
            HttpResponse<InputStream> response = pending.get(c.readTimeoutMs(), TimeUnit.MILLISECONDS);
            try (InputStream stream = response.body()) {
                long remaining = TimeUnit.MILLISECONDS.toNanos(c.readTimeoutMs()) - (System.nanoTime() - start);
                if (remaining <= 0) throw error(TIMEOUT, write);
                timer = deadlines.schedule(() -> {
                    expired.set(true);
                    http.shutdownNow();
                    try { stream.close(); } catch (IOException ignored) { }
                }, remaining, TimeUnit.NANOSECONDS);
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    throw error(HTTP_REJECTED, write);
                }
                T result = reader.read(response);
                if (expired.get() || System.nanoTime() - start >= TimeUnit.MILLISECONDS.toNanos(c.readTimeoutMs())) throw error(TIMEOUT, write);
                return result;
            }
        } catch (RagflowClientException ex) { throw ex; }
        catch (TimeoutException ex) { throw error(TIMEOUT, write); }
        catch (InterruptedException ex) { Thread.currentThread().interrupt(); throw error(TRANSPORT, write); }
        catch (ExecutionException ex) { throw error(ex.getCause() instanceof HttpTimeoutException ? TIMEOUT : TRANSPORT, write); }
        catch (IOException ex) { throw error(expired.get() ? TIMEOUT : TRANSPORT, write); }
        catch (RuntimeException ex) { throw error(expired.get() ? TIMEOUT : MALFORMED_RESPONSE, write); }
        finally {
            if (timer != null) timer.cancel(false);
            if (pending != null && !pending.isDone()) pending.cancel(true);
            http.shutdownNow();
        }
    }
    private static RagflowClientException error(RagflowClientException.Kind kind, boolean unknown) { return new RagflowClientException(kind, unknown); }
    private static void require(boolean valid) { if (!valid) throw error(INVALID_REQUEST, false); }
    private static void shape(boolean valid) { if (!valid) throw error(MALFORMED_RESPONSE, false); }
    private static String id(String value) {
        require(value != null && value.matches("[A-Za-z0-9_-]{1,128}")); return value;
    }
    private static String text(String value, int max) { require(value != null && !value.isBlank() && value.length() <= max); return value; }
    private static String query(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }
    private static String paging(int page, int size) {
        require(page >= 1 && size >= 1 && size <= PAGE_MAX); return "?page=" + page + "&page_size=" + size;
    }
    private static List<String> ids(Collection<String> values) {
        require(values != null && !values.isEmpty() && values.size() <= CANDIDATES_MAX);
        List<String> result = values.stream().map(RagflowHttpClient::id).distinct().toList();
        require(result.size() == values.size()); return result;
    }
    private static String ds(String dataset) { return "/datasets/" + id(dataset); }
    private static String docs(String dataset) { return ds(dataset) + "/documents"; }
    private static String doc(String dataset, String document) { return docs(dataset) + "/" + id(document); }
    private static String chunks(String dataset, String document) { return doc(dataset, document) + "/chunks"; }
    private static Map<String,Object> params(Object... pairs) {
        Map<String,Object> result = new LinkedHashMap<>();
        for (int i=0;i<pairs.length;i+=2) if (pairs[i+1] != null) result.put((String)pairs[i], pairs[i+1]);
        return result;
    }
    private static String parser(String value) { require(PARSERS.contains(value)); return value; }
    private static String documentParser(String value) { return "general".equals(parser(value)) ? "naive" : value; }
    /** Shared canonical dataset component whitelist. */
    public static Map<String,Object> datasetParserOptions(String parser, Map<String,Object> config) {
        return RagflowParserConfigService.validate(parser, config);
    }
    public static Map<String,Object> documentParserOptions(Map<String,Object> config) {
        if (config == null || config.isEmpty()) return null;
        Map<String,Object> result = new LinkedHashMap<>();
        config.forEach((k,v) -> {
            require(v != null && (switch (k) {
                case "chunk_token_num" -> v instanceof Integer n && n > 0 && n <= 4096;
                case "delimiter" -> v instanceof String s && s.length() <= 128;
                case "layout_recognize" -> "DeepDOC".equals(v);
                default -> false;
            })); result.put(k,v);
        });
        return result;
    }
    public static Map<String,Object> metadata(Map<String,Object> fields) {
        if (fields == null) return null;
        require(fields.size() <= 100);
        Map<String,Object> result = new LinkedHashMap<>();
        fields.forEach((k,v) -> {
            text(k,128); require(v instanceof String s && s.length() <= 4096 || v instanceof Boolean || v instanceof Integer || v instanceof Long || v instanceof BigDecimal);
            result.put(k,v);
        }); return result;
    }
    private static List<String> keywords(List<String> values) {
        if (values == null) return null;
        require(values.size() <= 100); return values.stream().map(v -> text(v, 255)).toList();
    }
    private HttpRequest.BodyPublisher jsonBody(Map<String,Object> data) {
        if (data == null) return null;
        byte[] bytes;
        try { bytes = json.writeValueAsBytes(data); } catch (RuntimeException ex) { throw error(INVALID_REQUEST, false); }
        require(bytes.length <= JSON_MAX);
        AtomicBoolean used = new AtomicBoolean();
        return HttpRequest.BodyPublishers.ofInputStream(() -> used.compareAndSet(false,true) ? new ByteArrayInputStream(bytes) : null);
    }
    private static byte[] bounded(InputStream input) throws IOException {
        byte[] bytes = input.readNBytes(JSON_MAX + 1);
        if (bytes.length > JSON_MAX) throw error(LIMIT_EXCEEDED, false); return bytes;
    }
    private JsonNode envelope(InputStream input, boolean write) throws IOException {
        JsonNode root;
        try { root = json.readTree(bounded(input)); }
        catch (RagflowClientException ex) { throw error(ex.getKind(), write); }
        catch (RuntimeException ex) { throw error(MALFORMED_RESPONSE, write); }
        if (root == null || !root.isObject() || !root.path("code").isIntegralNumber() || !root.path("code").canConvertToInt()) throw error(MALFORMED_RESPONSE, write);
        if (root.path("code").intValue() != 0) throw error(BUSINESS_REJECTED, false);
        return root;
    }
    private <T> T call(RagflowConnection c, String method, String path, Map<String,Object> payload, boolean write, Function<JsonNode,T> decode) {
        return exchange(c, method, path, payload == null ? null : "application/json", jsonBody(payload), write, r -> {
            JsonNode data = envelope(r.body(), write).path("data");
            try { return decode.apply(data); }
            catch (RagflowClientException ex) { throw error(ex.getKind(), write); }
            catch (RuntimeException ex) { throw error(MALFORMED_RESPONSE, write); }
        });
    }
    private void ack(RagflowConnection c, String method, String path, Map<String,Object> payload) { call(c,method,path,payload,true,data -> null); }
    private static String str(JsonNode n, String field) {
        JsonNode value = n.path(field); shape(value.isTextual() && !value.asText().isBlank()); return value.asText();
    }
    private static String opt(JsonNode n,String field) {
        JsonNode v=n.path(field); if(v.isMissingNode()||v.isNull()) return null; shape(v.isTextual()); return v.asText();
    }
    private static String remoteId(JsonNode n,String field) {
        String value=str(n,field); shape(value.matches("[A-Za-z0-9_-]{1,128}")); return value;
    }
    private static String exact(JsonNode n,String field,String expected) { String actual=remoteId(n,field); shape(actual.equals(expected)); return actual; }
    private static Integer number(JsonNode n,String field) {
        JsonNode v=n.path(field); if(v.isMissingNode()||v.isNull()) return null; shape(v.isIntegralNumber()&&v.canConvertToInt()&&v.intValue()>=0); return v.intValue();
    }
    private static Long longNumber(JsonNode n,String field) {
        JsonNode v=n.path(field); if(v.isMissingNode()||v.isNull()) return null; shape(v.isIntegralNumber()&&v.canConvertToLong()&&v.longValue()>=0); return v.longValue();
    }
    private static BigDecimal decimal(JsonNode n,String field) {
        JsonNode v=n.path(field); if(v.isMissingNode()||v.isNull()) return null; shape(v.isNumber()); return v.decimalValue();
    }
    private static Boolean bool(JsonNode n,String field) {
        JsonNode v=n.path(field); if(v.isMissingNode()||v.isNull()) return null;
        if(v.isBoolean()) return v.booleanValue(); if(v.isIntegralNumber() && v.canConvertToInt() && (v.intValue()==0||v.intValue()==1)) return v.intValue()==1;
        throw error(MALFORMED_RESPONSE,false);
    }
    private static <T> List<T> rows(JsonNode array,int max,Function<JsonNode,T> convert) {
        shape(array.isArray() && array.size()<=max); List<T> result=new ArrayList<>(); Set<String> ids=new HashSet<>();
        for(JsonNode n:array) { shape(n.isObject()); if(n.hasNonNull("id")) shape(ids.add(remoteId(n,"id"))); result.add(convert.apply(n)); } return List.copyOf(result);
    }
    private static <T> RagflowResponse<T> page(List<T> rows, Long total, int page,int size) {
        shape(total!=null && (rows.isEmpty() || ((long)page-1)*size+rows.size()<=total)); return new RagflowResponse<>(rows,total);
    }
    private static RagflowDatasetDTO dataset(JsonNode n,String expected) {
        shape(n.isObject()); String id=remoteId(n,"id"); if(expected!=null) shape(expected.equals(id));
        String permission=str(n,"permission"); shape("me".equals(permission));
        return new RagflowDatasetDTO(id, remoteId(n,"tenant_id"), permission, str(n,"name"), opt(n,"embedding_model"), opt(n,"parser_id"),
                number(n,"document_count"), number(n,"chunk_count"));
    }
    @Override public RagflowDatasetDTO createDataset(RagflowConnection c,String name,String embedding,String parser,Map<String,Object> config) {
        require(RagflowParserConfigService.validEmbedding(embedding));
        return call(c,"POST","/datasets",params("name",text(name,100),"parse_type",1,"parser_id",parser(parser),"embedding_model",embedding,
                "permission","me","parser_config",datasetParserOptions(parser,config)),true,n -> dataset(n,null));
    }
    @Override public void updateDataset(RagflowConnection c,String dataset,String name,String description,String parser,Map<String,Object> config) {
        updateDataset(c,dataset,name,description,parser,config,null);
    }
    @Override public void updateDataset(RagflowConnection c,String dataset,String name,String description,String parser,Map<String,Object> config,String embedding) {
        require(description==null||description.length()<=500);
        require(embedding==null || RagflowParserConfigService.validEmbedding(embedding));
        // A component configuration must be tied to its explicit supported parser.
        require(config==null || parser!=null);
        Map<String,Object> options = config == null ? null : datasetParserOptions(parser,config);
        ack(c,"PUT",ds(dataset),params("name",name==null?null:text(name,100),"description",description,
                "parse_type",parser==null?null:1,"parser_id",parser==null?null:parser(parser),"parser_config",options,"embedding_model",embedding));
    }
    @Override public void deleteDataset(RagflowConnection c,String dataset) { ack(c,"DELETE","/datasets",params("ids",List.of(id(dataset)),"delete_all",false)); }
    @Override public RagflowResponse<RagflowDatasetDTO> listDatasets(RagflowConnection c,String dataset,int page,int size) {
        String path="/datasets"+paging(page,size)+"&id="+query(id(dataset));
        return exchange(c,"GET",path,null,null,false,r -> {
            JsonNode root=envelope(r.body(),false);
            List<RagflowDatasetDTO> found=rows(root.path("data"),size,x -> dataset(x,dataset));
            Long total=longNumber(root,"total"); shape(found.size()<=1 && total!=null && total<=1);
            return page(found,total,page,size);
        });
    }
    private static String parseState(JsonNode n) {
        JsonNode run=n.path("run"); if(run.isMissingNode()||run.isNull()) return "UNKNOWN";
        String state=run.asText(); return switch(state) {
            case "0","UNSTART" -> "UNSTART"; case "1","RUNNING" -> "RUNNING";
            case "2","CANCEL" -> "CANCEL"; case "3","DONE" -> "SUCCESS"; case "4","FAIL" -> "FAIL";
            case "5","SCHEDULE" -> "SCHEDULE"; default -> "UNKNOWN";
        };
    }
    private static RagflowDocumentDTO document(JsonNode n,String dataset,String document,String association) {
        String actual=exact(n,association,dataset); String remote=remoteId(n,"id");
        if(document!=null) shape(document.equals(remote));
        String other="dataset_id".equals(association)?"knowledgebase_id":"dataset_id";
        if(n.hasNonNull(other)) exact(n,other,dataset);
        return new RagflowDocumentDTO(remote,actual,str(n,"name"),parseState(n),decimal(n,"progress"),number(n,"chunk_count"),longNumber(n,"size"),bool(n,"enabled"));
    }
    @Override public RagflowDocumentDTO uploadDocument(RagflowConnection c,String dataset,String filename,long length,InputStream file) {
        require(file!=null && length>=0 && length<=FILE_MAX && filename!=null && filename.length()<=255 && !filename.isBlank()
                && filename.chars().noneMatch(ch -> ch<32||ch==127||ch=='"'||ch=='/'||ch=='\\'));
        String path=docs(dataset), boundary="eai-"+UUID.randomUUID();
        byte[] head=("--"+boundary+"\r\nContent-Disposition: form-data; name=\"type\"\r\n\r\nlocal\r\n--"+boundary
                +"\r\nContent-Disposition: form-data; name=\"file\"; filename=\""+filename+"\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8);
        byte[] tail=("\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.UTF_8);
        AtomicBoolean used=new AtomicBoolean();
        InputStream exact=new FilterInputStream(file) {
            long remaining=length;
            @Override public int read(byte[] b,int off,int len) throws IOException {
                if(remaining==0) { if(super.read()!=-1) throw new IOException(); return -1; }
                int n=super.read(b,off,(int)Math.min(len,remaining)); if(n<0) throw new IOException(); remaining-=n; return n;
            }
            @Override public int read() throws IOException { byte[] b=new byte[1]; return read(b,0,1)<0?-1:b[0]&255; }
        };
        try(file) {
            HttpRequest.BodyPublisher body=HttpRequest.BodyPublishers.concat(HttpRequest.BodyPublishers.ofByteArray(head),
                    HttpRequest.BodyPublishers.fromPublisher(HttpRequest.BodyPublishers.ofInputStream(() -> used.compareAndSet(false,true)?exact:null),length),HttpRequest.BodyPublishers.ofByteArray(tail));
            return exchange(c,"POST",path,"multipart/form-data; boundary="+boundary,body,true,r -> {
                JsonNode n=envelope(r.body(),true).path("data"); try {
                    List<RagflowDocumentDTO> docs=rows(n,1,x->document(x,dataset,null,"dataset_id")); shape(docs.size()==1); return docs.getFirst();
                } catch (RuntimeException ex) { throw error(MALFORMED_RESPONSE,true); }
            });
        } catch(IOException ex) { throw error(TRANSPORT,true); }
    }
    @Override public RagflowResponse<RagflowDocumentDTO> listDocuments(RagflowConnection c,String dataset,String document,int page,int size) {
        return call(c,"GET",docs(dataset)+paging(page,size)+(document==null?"":"&id="+query(id(document))),null,false,n -> {
            var list=rows(n.path("docs"),size,x->document(x,dataset,document,"knowledgebase_id"));
            shape(document==null||list.size()<=1); return page(list,longNumber(n,"total_datasets"),page,size);
        });
    }
    @Override public RagflowDocumentDTO updateDocument(RagflowConnection c,String dataset,String document,String name,Map<String,Object> fields,String parser,Map<String,Object> config,Boolean enabled) {
        return call(c,"PATCH",doc(dataset,document),params("name",name==null?null:text(name,255),"meta_fields",metadata(fields),"chunk_method",parser==null?null:documentParser(parser),"parser_config",documentParserOptions(config),"enabled",enabled==null?null:enabled?1:0),true,n->document(n,dataset,document,"dataset_id"));
    }
    @Override public void downloadDocument(RagflowConnection c,String dataset,String document,OutputStream destination) {
        require(destination!=null);
        exchange(c,"GET",doc(dataset,document),null,null,false,r -> {
            String type=r.headers().firstValue("Content-Type").orElse("").toLowerCase(Locale.ROOT);
            String disposition=r.headers().firstValue("Content-Disposition").orElse("").toLowerCase(Locale.ROOT);
            if(type.contains("json") && !disposition.startsWith("attachment")) { envelope(r.body(),false); throw error(MALFORMED_RESPONSE,false); }
            if(!disposition.startsWith("attachment") || type.contains("json") || type.contains("text/html") || type.contains("svg") || r.statusCode()!=200) throw error(MALFORMED_RESPONSE,false);
            if(r.headers().firstValueAsLong("Content-Length").orElse(0L)>FILE_MAX) throw error(LIMIT_EXCEEDED,false);
            byte[] buf=new byte[8192]; long count=0; int n;
            while((n=r.body().read(buf))!=-1) { count+=n; if(count>FILE_MAX) throw error(LIMIT_EXCEEDED,false); destination.write(buf,0,n); }
            if (r.headers().firstValueAsLong("Content-Length").isPresent() && r.headers().firstValueAsLong("Content-Length").getAsLong()!=count) throw error(MALFORMED_RESPONSE,false);
            return null;
        });
    }
    @Override public void deleteDocument(RagflowConnection c,String dataset,String document) { ack(c,"DELETE",docs(dataset),params("ids",List.of(id(document)),"delete_all",false)); }
    @Override public void startParse(RagflowConnection c,String dataset,List<String> documents) { ack(c,"POST",ds(dataset)+"/chunks",params("document_ids",ids(documents))); }
    @Override public void stopParse(RagflowConnection c,String dataset,List<String> documents) { ack(c,"DELETE",ds(dataset)+"/chunks",params("document_ids",ids(documents))); }
    private static RagflowChunkDTO chunk(JsonNode n,String dataset,String document) {
        if(n.hasNonNull("dataset_id")) exact(n,"dataset_id",dataset);
        if(n.hasNonNull("document_id")) exact(n,"document_id",document);
        if(n.hasNonNull("doc_id")) exact(n,"doc_id",document);
        var values=n.path("important_keywords");
        List<String> keywords=null;
        if (!values.isMissingNode() && !values.isNull()) {
            shape(values.isArray() && values.size()<=100);
            var list=new ArrayList<String>();
            for (JsonNode value:values) { shape(value.isTextual() && value.asText().length()<=255); list.add(value.asText()); }
            keywords=List.copyOf(list);
        }
        return new RagflowChunkDTO(remoteId(n,"id"),dataset,document,str(n,"content"),bool(n,"available"),decimal(n,"similarity"),keywords);
    }
    @Override public RagflowResponse<RagflowChunkDTO> listChunks(RagflowConnection c,String dataset,String document,int page,int size) {
        return call(c,"GET",chunks(dataset,document)+paging(page,size),null,false,n -> {
            JsonNode doc=n.path("doc"); exact(doc,"id",document); exact(doc,"dataset_id",dataset); if(doc.hasNonNull("knowledgebase_id")) exact(doc,"knowledgebase_id",dataset);
            var result=page(rows(n.path("chunks"),size,x->{ exact(x,"document_id",document); return chunk(x,dataset,document); }),longNumber(n,"total"),page,size);
            shape(result.rows().size()==Math.min(size,Math.max(0,result.total()-((long)page-1)*size)));
            return result;
        });
    }
    @Override public RagflowChunkDTO addChunk(RagflowConnection c,String dataset,String document,String content,List<String> keywords) {
        return call(c,"POST",chunks(dataset,document),params("content",text(content,65536),"important_keywords",keywords(keywords)),true,n->{ JsonNode created=n.path("chunk"); exact(created,"dataset_id",dataset); exact(created,"document_id",document); return chunk(created,dataset,document); });
    }
    @Override public void updateChunk(RagflowConnection c,String dataset,String document,String chunk,String content,List<String> keywords) { ack(c,"PATCH",chunks(dataset,document)+"/"+id(chunk),params("content",text(content,65536),"important_keywords",keywords(keywords))); }
    @Override public void deleteChunk(RagflowConnection c,String dataset,String document,String chunk) { ack(c,"DELETE",chunks(dataset,document),params("chunk_ids",List.of(id(chunk)),"delete_all",false)); }
    @Override public void setChunkAvailability(RagflowConnection c,String dataset,String document,List<String> chunkIds,boolean available) { ack(c,"PATCH",chunks(dataset,document),params("chunk_ids",ids(chunkIds),"available",available)); }
    @Override public RagflowRetrievalResponse retrieve(RagflowConnection c,RagflowRetrievalRequest request) {
        require(request!=null && request.config()!=null && !request.allowedDocuments().isEmpty());
        text(request.embeddingModel(),255);
        var allowed=request.allowedDocuments(); List<String> datasets=ids(allowed.keySet()); Set<String> documents=new LinkedHashSet<>();
        for(String dataset:datasets) for(String document:ids(allowed.get(dataset))) require(documents.add(document));
        require(documents.size()<=CANDIDATES_MAX);
        RagflowRetrievalConfig cfg=request.config(); Integer top=cfg.topK(), count=cfg.candidateCount();
        require(cfg.complete());
        String rerank=cfg.rerankModel()==null?null:text(cfg.rerankModel(),255);
        return call(c,"POST","/retrieval",params("question",text(request.question(),32768),"dataset_ids",datasets,"document_ids",List.copyOf(documents),
                "page",1,"page_size",top,"similarity_threshold",cfg.similarityThreshold(),"keywords_similarity_weight",cfg.keywordWeight(),
                "knn_top_k",count,"knn_num_candidates",count,"rerank_candidates_count",count,"rerank_id",rerank,"include_knowledge_compilation",false,"use_kg",false,"highlight",false),false,n -> {
            Set<String> seen=new HashSet<>();
            List<RagflowChunkDTO> hits=rows(n.path("chunks"),top,x->{
                String dataset=remoteId(x,"dataset_id"),document=remoteId(x,"document_id");
                shape(allowed.containsKey(dataset)&&allowed.get(dataset).contains(document));
                if(x.has("available")) shape(x.path("available").isBoolean());
                RagflowChunkDTO hit=chunk(x,dataset,document); shape(seen.add(hit.id())); return hit;
            });
            // Never return upstream totals, names or aggregates. If supplied, ensure each aggregate belongs to the request.
            JsonNode aggs=n.path("doc_aggs");
            Set<String> aggregateIds=new HashSet<>();
            rows(aggs,CANDIDATES_MAX,a->{
                String document=remoteId(a,"doc_id"); shape(documents.contains(document) && aggregateIds.add(document));
                if(a.hasNonNull("document_id")) exact(a,"document_id",document);
                if(a.hasNonNull("dataset_id")) { String dataset=remoteId(a,"dataset_id"); shape(allowed.containsKey(dataset)&&allowed.get(dataset).contains(document)); }
                shape(longNumber(a,"count")!=null); return document;
            });
            Long total=longNumber(n,"total"); shape(total!=null && total>=hits.size());
            return new RagflowRetrievalResponse(hits);
        });
    }
}
