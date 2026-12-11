package cn.iocoder.yudao.module.enterpriseai.service.knowledge;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.chunk.AiKnowledgeChunkVO.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.*;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.dto.RagflowChunkDTO;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.*;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import java.util.*;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.permission.AiKnowledgeActionEnum.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskOperation.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskStatus.*;

@Service("enterpriseAiKnowledgeChunkService")
public class AiKnowledgeChunkServiceImpl {
    @Resource private AiKnowledgeDocumentServiceImpl documentService;
    @Resource private AiKnowledgeDocumentMapper documents;
    @Resource private AiKnowledgeMapper knowledge;
    @Resource private AiKnowledgeTaskMapper tasks;
    @Resource private AiRagflowConfigMapper configs;
    @Resource private AiAccessPolicyService policy;
    @Resource private RagflowClient client;
    @Resource private AiKnowledgeTaskService executor;

    private AiKnowledgeDocumentServiceImpl.Scope scope(AiAccessContext u,Long id) {
        boolean read=policy.canKnowledge(u,id,READ_SOURCE),manage=policy.canKnowledge(u,id,DOC_MANAGE)&&documentService.hasChunkWrite(u);
        if(!read && !manage) throw exception(RESOURCE_ACCESS_DENIED);
        var k=documentService.library(u,id,false); var c=configs.summary(u.getTenantId());
        if(!documentService.usable(k,c) || !Objects.equals(k.getStatus(),0) || tasks.hasDeleteIntent(u.getTenantId(),id,false)) throw exception(RESOURCE_ACCESS_DENIED);
        if(manage) policy.requireManagementScope(u,k.getOwnerDeptId(),k.getUserId());
        Set<String> actions=new LinkedHashSet<>(); if(read) actions.add(READ_SOURCE.name()); if(manage) actions.add(DOC_MANAGE.name());
        return new AiKnowledgeDocumentServiceImpl.Scope(u,k,c,manage,Set.copyOf(actions));
    }
    public List<Knowledge> knowledgeSimpleList() {
        var u=documentService.actor(KNOWLEDGE_CHUNK_QUERY);
        Set<Long> ids=new HashSet<>(policy.listKnowledgeIds(u,READ_SOURCE));
        if(documentService.hasChunkWrite(u)) ids.addAll(policy.listKnowledgeIds(u,DOC_MANAGE));
        if(ids.isEmpty()) return List.of();
        var rows=knowledge.selectList(new QueryWrapper<AiKnowledgeDO>().select("id").eq("tenant_id",u.getTenantId()).in("id",ids).eq("status",0).eq("sync_status","READY").orderByAsc("id"));
        List<Knowledge> result=new ArrayList<>();
        for(var row:rows) {
            try { var s=scope(u,row.getId()); var k=s.library(); result.add(new Knowledge(k.getId(),k.getName(),k.getStatus(),k.getSyncStatus(),s.actions())); }
            catch(ServiceException ignored) { /* permission or mapping changed since enumeration */ }
        }
        return List.copyOf(result);
    }
    private boolean writable(AiKnowledgeDocumentServiceImpl.Scope s,AiKnowledgeDocumentDO d,AiKnowledgeTaskOperation op,boolean lock) {
        if(!s.managed() || !documentService.function(s.actor(),op.permission()) || !documentService.mutable(s,d,lock)
                || !Objects.equals(s.library().getStatus(),0) || !Objects.equals(d.getStatus(),0) || !"SUCCESS".equals(d.getParseStatus())
                || !AiKnowledgeDocumentServiceImpl.remote(d.getRagflowDocumentId()) || !AiKnowledgeDocumentServiceImpl.noStagedFile(d)
                || tasks.hasDeleteIntent(d.getTenantId(),d.getKnowledgeId(),lock)) return false;
        if("READY".equals(d.getSyncStatus())) return documentService.stableParseIntent(s,d,lock);
        if(!op.chunkContent() || !"FAILED".equals(d.getSyncStatus())) return false;
        var t=tasks.documentIntent(d.getTenantId(),d.getKnowledgeId(),d.getId(),d.getRevision(),lock);
        return t!=null && t.getOperation()==op && t.getTaskStatus()==FAILED && t.getLeaseToken()==null && t.getNextRunTime()==null
                && t.getRequestMeta()!=null && Objects.equals(t.getRequestMeta().documentVersion(),d.getVersion())
                && Objects.equals(t.getRequestMeta().knowledgeRevision(),s.library().getRevision()) && Objects.equals(t.getConfigId(),s.config().getId())
                && Objects.equals(t.getConfigRevision(),s.config().getRevision()) && Objects.equals(t.getRemoteDatasetId(),s.library().getRagflowDatasetId())
                && Objects.equals(t.getRemoteDocumentId(),d.getRagflowDocumentId());
    }
    public PageResult<Document> documentPage(DocumentPage req) {
        var s=scope(documentService.actor(KNOWLEDGE_CHUNK_QUERY),req.getKnowledgeId());
        checkPage(req.getPageNo(),req.getPageSize());
        var q=documentService.docQuery(s.actor()).eq("knowledge_id",s.library().getId()).eq("status",0).eq("parse_status","SUCCESS")
                .isNull("pending_name").isNull("pending_file_type").isNull("pending_file_size").isNull("pending_mime_type").apply("ragflow_document_id REGEXP '^[A-Za-z0-9_-]{1,128}$'")
                .like(req.getName()!=null&&!req.getName().isBlank(),"name",req.getName());
        if(s.managed()) q.and(w->w.eq("sync_status","READY").or().in("sync_status","FAILED","UNKNOWN","PENDING","SYNCING")
                .apply("EXISTS (SELECT 1 FROM eai_knowledge_task t WHERE t.tenant_id=eai_knowledge_document.tenant_id AND t.knowledge_id=eai_knowledge_document.knowledge_id AND t.document_id=eai_knowledge_document.id AND t.target_revision=eai_knowledge_document.revision AND t.deleted=0 AND t.operation IN ('CREATE_CHUNK','UPDATE_CHUNK','DELETE_CHUNK','UPDATE_CHUNK_STATUS'))"));
        else q.eq("sync_status","READY");
        var page=documents.selectPage(req,q.orderByDesc("id"));
        return new PageResult<>(page.getList().stream().map(d->new Document(d.getId(),d.getKnowledgeId(),d.getName(),d.getVersion(),s.managed()?d.getRevision():null,
                d.getStatus(),d.getSyncStatus(),d.getParseStatus(),d.getChunkCount(),s.actions().contains(READ_SOURCE.name())&&documentService.sourceEligible(s,d)&&documentService.stableParseIntent(s,d,false),
                writable(s,d,CREATE_CHUNK,false),writable(s,d,UPDATE_CHUNK,false),writable(s,d,DELETE_CHUNK,false),writable(s,d,UPDATE_CHUNK_STATUS,false),s.managed())).toList(),page.getTotal());
    }
    private static void checkPage(Integer page,Integer size) {
        if(page==null || page<1 || size==null || size<1 || size>RagflowApiVersion.PAGE_MAX) throw exception(RESOURCE_NOT_AVAILABLE);
    }
    private AiKnowledgeDocumentServiceImpl.Snapshot read(Long id) {
        var a=documentService.source(id,KNOWLEDGE_CHUNK_QUERY,READ_SOURCE);
        if(!"SUCCESS".equals(a.document().getParseStatus()) || !documentService.stableParseIntent(a.scope(),a.document(),false)
                || tasks.hasDocumentObservation(a.document().getTenantId(),a.document().getKnowledgeId(),a.document().getId(),false)) throw exception(RESOURCE_NOT_AVAILABLE);
        return a;
    }
    private Row row(AiKnowledgeDocumentServiceImpl.Snapshot s,RagflowChunkDTO c) {
        var d=s.document(); boolean manage=policy.canKnowledge(s.scope().actor(),d.getKnowledgeId(),DOC_MANAGE);
        return new Row(d.getId(),c.id(),c.content(),c.keywords(),c.available(),d.getVersion(),manage?d.getRevision():null);
    }
    public PageResult<Row> page(ChunkPage req) {
        checkPage(req.getPageNo(),req.getPageSize()); var a=read(req.getDocumentId());
        try {
            var r=RagflowChunkService.page(client,documentService.connection(a),a.scope().library().getRagflowDatasetId(),a.document().getRagflowDocumentId(),req.getPageNo(),req.getPageSize());
            documentService.recheck(a,KNOWLEDGE_CHUNK_QUERY,READ_SOURCE);
            return new PageResult<>(r.rows().stream().map(c->row(a,c)).toList(),r.total());
        } catch(RagflowClientException ex) { throw exception(SYNC_FAILED); }
    }
    public Row get(Long id,String chunkId) {
        if(!RagflowChunkService.validId(chunkId)) throw exception(RESOURCE_NOT_AVAILABLE);
        var a=read(id);
        try {
            var r=RagflowChunkService.prove(client,documentService.connection(a),a.scope().library().getRagflowDatasetId(),a.document().getRagflowDocumentId(),List.of(chunkId));
            documentService.recheck(a,KNOWLEDGE_CHUNK_QUERY,READ_SOURCE); return row(a,r.get(chunkId));
        } catch(RagflowClientException ex) { throw exception(SYNC_FAILED); }
    }
    public Mutation create(Create r) { return mutate(r.documentId(),r.revision(),CREATE_CHUNK,List.of(),null,new RagflowChunkService.Content(r.content(),r.keywords())); }
    public Mutation update(Update r) { return mutate(r.documentId(),r.revision(),UPDATE_CHUNK,List.of(r.chunkId()),null,new RagflowChunkService.Content(r.content(),r.keywords())); }
    public Mutation status(Status r) { return mutate(r.documentId(),r.revision(),UPDATE_CHUNK_STATUS,r.chunkIds(),r.available(),null); }
    public Mutation delete(Long id,String chunkId,Long revision) { return mutate(id,revision,DELETE_CHUNK,List.of(chunkId),null,null); }
    private Mutation mutate(Long id,Long revision,AiKnowledgeTaskOperation op,List<String> ids,Boolean available,RagflowChunkService.Content content) {
        if(ids==null || ids.size()>20 || ids.stream().anyMatch(x->!RagflowChunkService.validId(x)) || new HashSet<>(ids).size()!=ids.size()
                || op==UPDATE_CHUNK_STATUS && (ids.isEmpty() || available==null)) throw exception(DOCUMENT_CONFIG_INVALID);
        var u=documentService.actor(op.permission()); var h=documentService.hint(u,id);
        var initial=documentService.writeScope(u,h.getKnowledgeId(),op.permission(),false);
        var original=documents.selectOne(documentService.docQuery(u).eq("knowledge_id",h.getKnowledgeId()).eq("id",id));
        if(original==null) throw exception(RESOURCE_ACCESS_DENIED);
        documentService.guardRevision(original,revision);
        if(!writable(initial,original,op,false)) throw exception(TASK_CONFLICT);
        // Persist only scoped IDs. A second bounded proof under the durable lease precedes the actual write.
        if(!ids.isEmpty()) {
            try {
                RagflowChunkService.prove(client,documentService.connection(new AiKnowledgeDocumentServiceImpl.Snapshot(initial,original)),
                        initial.library().getRagflowDatasetId(),original.getRagflowDocumentId(),ids);
            } catch(RagflowClientException ex) { throw exception(SYNC_FAILED); }
        }
        Long taskId=documentService.tx(()->{
            var s=documentService.writeScope(documentService.actor(op.permission()),h.getKnowledgeId(),op.permission(),true);
            var d=documentService.lockedDoc(s,id); documentService.guardRevision(d,revision); documentService.requireIdle(s);
            if(!writable(s,d,op,true) || !Objects.equals(initial.config().getId(),s.config().getId())
                    || !Objects.equals(initial.config().getRevision(),s.config().getRevision()) || !Objects.equals(initial.library().getRevision(),s.library().getRevision())
                    || !Objects.equals(initial.library().getRagflowDatasetId(),s.library().getRagflowDatasetId())
                    || !Objects.equals(original.getRagflowDocumentId(),d.getRagflowDocumentId()) || !Objects.equals(original.getVersion(),d.getVersion())) throw exception(TASK_CONFLICT);
            if("FAILED".equals(d.getSyncStatus())) {
                var prior=tasks.documentIntent(d.getTenantId(),d.getKnowledgeId(),d.getId(),d.getRevision(),true);
                if(prior==null || tasks.update(null,new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<AiKnowledgeTaskDO>()
                        .eq("tenant_id",d.getTenantId()).eq("id",prior.getId()).eq("task_status",FAILED.name()).eq("target_revision",d.getRevision())
                        .set("task_status",CANCELLED.name()).set("error_code","SUPERSEDED").set("error_message","已由明确重新提交的分段内容任务取代"))!=1) throw exception(TASK_CONFLICT);
            }
            long next=Math.incrementExact(d.getRevision());
            documentService.save(d,documentService.guard(d).set("revision",next).set("sync_status","PENDING").set("sync_error",null));
            var meta=AiKnowledgeTaskMeta.chunk(s.library().getRevision(),d.getVersion(),ids,available,content==null?null:content.digest());
            return executor.enqueue(s.actor(),new AiKnowledgeTaskService.Request(s.library().getId(),id,s.config().getId(),s.config().getRevision(),next,op,UUID.randomUUID().toString(),meta));
        });
        try { executor.dispatch(taskId,content==null?null:AiKnowledgeTaskService.Upload.chunk(content)); }
        catch(RuntimeException ex) { /* durable task remains the authority */ }
        var result=tasks.find(u.getTenantId(),taskId);
        return new Mutation(id,taskId,result==null?UNKNOWN:result.getTaskStatus(),result==null?"操作结果未确认，请刷新后核对":result.getErrorMessage());
    }
}
