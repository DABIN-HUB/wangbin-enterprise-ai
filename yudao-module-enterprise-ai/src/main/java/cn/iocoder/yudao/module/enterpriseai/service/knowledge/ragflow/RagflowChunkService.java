package cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge.AiKnowledgeDocumentMapper;
import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskOperation;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.*;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.dto.RagflowChunkDTO;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.AiKnowledgeDocumentDO;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskOperation.*;

@Configuration(proxyBeanMethods=false)
public class RagflowChunkService {
    public static final int PROOF_PAGES=5;
    public static final int PROOF_SIZE=50;
    public record Content(String content,List<String> keywords) {
        public Content {
            if(content==null || content.isBlank() || content.length()>65536 || keywords!=null &&
                    (keywords.size()>100 || keywords.stream().anyMatch(k->k==null || k.isBlank() || k.length()>255)))
                throw exception(DOCUMENT_CONFIG_INVALID);
            if(keywords!=null) keywords=List.copyOf(keywords);
        }
        public String digest() {
            try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(JsonUtils.toJsonString(this).getBytes(StandardCharsets.UTF_8))); }
            catch(NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
        }
        @Override public String toString() { return "Content[redacted]"; }
    }
    public static boolean validId(String id) { return id!=null && id.matches("[A-Za-z0-9_-]{1,128}"); }
    public static RagflowConnection proofConnection(RagflowConnection c) {
        return new RagflowConnection(c.tenantId(),c.configId(),c.revision(),c.baseUrl(),c.apiVersion(),c.apiKey(),Math.min(c.connectTimeoutMs(),3000),Math.min(c.readTimeoutMs(),10000));
    }
    public static RagflowResponse<RagflowChunkDTO> page(RagflowClient client,RagflowConnection c,String dataset,String doc,int page,int size) {
        var result=client.listChunks(c,dataset,doc,page,size);
        if(result==null || result.total()<0 || result.total()>Integer.MAX_VALUE || result.rows().size()!=Math.min(size,Math.max(0,result.total()-((long)page-1)*size))) throw exception(SYNC_FAILED);
        Set<String> seen=new HashSet<>();
        for(var row:result.rows()) if(!Objects.equals(dataset,row.datasetId()) || !Objects.equals(doc,row.documentId()) || !validId(row.id()) || !seen.add(row.id()) || row.available()==null || row.content()==null) throw exception(SYNC_FAILED);
        return result;
    }
    /** Fixed scoped scan; never send an unproved chunk identifier to a mutation. */
    public static Map<String,RagflowChunkDTO> prove(RagflowClient client,RagflowConnection c,String dataset,String doc,List<String> ids) {
        if(ids.isEmpty()) return Map.of();
        Set<String> target=new HashSet<>(ids),seen=new HashSet<>(); Map<String,RagflowChunkDTO> found=new HashMap<>(); Long total=null;
        for(int p=1;p<=PROOF_PAGES;p++) {
            var result=page(client,proofConnection(c),dataset,doc,p,PROOF_SIZE);
            if(total!=null && total!=result.total()) throw exception(SYNC_FAILED);
            total=result.total();
            for(var row:result.rows()) {
                if(!seen.add(row.id())) throw exception(SYNC_FAILED);
                if(target.contains(row.id())) found.put(row.id(),row);
            }
            if(found.size()==target.size()) return found;
            if((long)p*PROOF_SIZE>=total) break;
        }
        throw exception(RESOURCE_NOT_AVAILABLE);
    }
    @Bean AiKnowledgeTaskHandler enterpriseAiCreateChunkHandler(RagflowClient c,AiKnowledgeDocumentMapper m) { return handler(CREATE_CHUNK,c,m); }
    @Bean AiKnowledgeTaskHandler enterpriseAiUpdateChunkHandler(RagflowClient c,AiKnowledgeDocumentMapper m) { return handler(UPDATE_CHUNK,c,m); }
    @Bean AiKnowledgeTaskHandler enterpriseAiDeleteChunkHandler(RagflowClient c,AiKnowledgeDocumentMapper m) { return handler(DELETE_CHUNK,c,m); }
    @Bean AiKnowledgeTaskHandler enterpriseAiChunkStatusHandler(RagflowClient c,AiKnowledgeDocumentMapper m) { return handler(UPDATE_CHUNK_STATUS,c,m); }
    private AiKnowledgeTaskHandler handler(AiKnowledgeTaskOperation op,RagflowClient client,AiKnowledgeDocumentMapper mapper) {
        return new AiKnowledgeTaskHandler() {
            @Override public AiKnowledgeTaskOperation operation() { return op; }
            @Override public Result write(Execution e,AiKnowledgeTaskService.Upload upload) {
                var t=e.target().task(); var m=t.getRequestMeta(); var c=e.connection(); String ds=t.getRemoteDatasetId(),doc=t.getRemoteDocumentId();
                Content body=upload==null?null:upload.chunk();
                switch(op) {
                    case CREATE_CHUNK -> client.addChunk(c,ds,doc,body.content(),body.keywords());
                    case UPDATE_CHUNK -> client.updateChunk(c,ds,doc,m.chunkIds().getFirst(),body.content(),body.keywords());
                    case DELETE_CHUNK -> client.deleteChunk(c,ds,doc,m.chunkIds().getFirst());
                    case UPDATE_CHUNK_STATUS -> client.setChunkAvailability(c,ds,doc,m.chunkIds(),m.chunkAvailable());
                    default -> throw exception(TASK_CONFLICT);
                }
                return Result.ack();
            }
            @Override public void commit(Target target,Result result) {
                var t=target.task(); var d=target.document();
                if(mapper.update(null,new UpdateWrapper<AiKnowledgeDocumentDO>().eq("tenant_id",t.getTenantId()).eq("knowledge_id",t.getKnowledgeId())
                        .eq("id",d.getId()).eq("revision",t.getTargetRevision()).eq("version",d.getVersion()).eq("ragflow_document_id",t.getRemoteDocumentId())
                        .set("version",Math.incrementExact(d.getVersion())))!=1) throw exception(TASK_CONFLICT);
            }
        };
    }
}
