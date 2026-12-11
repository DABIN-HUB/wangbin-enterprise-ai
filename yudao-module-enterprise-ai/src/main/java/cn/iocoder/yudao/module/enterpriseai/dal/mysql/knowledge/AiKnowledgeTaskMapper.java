package cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.AiKnowledgeTaskDO;
import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskStatus;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.apache.ibatis.annotations.*;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

import static cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskStatus.*;

@Mapper
@Component("enterpriseAiKnowledgeTaskMapper")
public interface AiKnowledgeTaskMapper extends BaseMapperX<AiKnowledgeTaskDO> {
    default QueryWrapper<AiKnowledgeTaskDO> tenant(Long tenant) {
        return new QueryWrapper<AiKnowledgeTaskDO>().eq("tenant_id", tenant);
    }
    default AiKnowledgeTaskDO find(Long tenant, Long id) {
        return selectOne(tenant(tenant).eq("id", id));
    }
    default AiKnowledgeTaskDO lock(Long tenant, Long id) {
        return selectOne(tenant(tenant).eq("id", id).last("FOR UPDATE"));
    }
    default AiKnowledgeTaskDO lockRequest(Long tenant, String key) {
        return selectOne(tenant(tenant).eq("request_key", key).last("FOR UPDATE"));
    }
    /** Caller owns config and knowledge row locks. Current read, not an old RR snapshot. */
    default boolean hasActive(Long tenant, Long knowledge, Long exceptId, boolean lock) {
        var query = tenant(tenant).select("id").eq("knowledge_id", knowledge)
                .ne(exceptId != null, "id", exceptId)
                .and(w -> w.in("task_status", PENDING.name(), RUNNING.name(), UNKNOWN.name())
                        .or().eq("chunk_count_pending", true)
                        .or().eq("operation","DELETE_DOCUMENT").in("task_status",FAILED.name(),CANCELLED.name())
                        .or().in("task_status", FAILED.name(), CANCELLED.name()).isNotNull("source_task_id")
                        .in("operation", "CLEANUP_REPLACED_DOCUMENT", "UPDATE_DOCUMENT"))
                .last(lock ? "LIMIT 1 FOR UPDATE" : "LIMIT 1");
        return selectOne(query) != null;
    }
    /** At most one continuation, enforced by tenant/source unique key. */
    default AiKnowledgeTaskDO continuation(Long tenant, Long sourceTaskId) {
        return selectOne(tenant(tenant).eq("source_task_id", sourceTaskId));
    }
    default AiKnowledgeTaskDO documentIntent(Long tenant, Long knowledge, Long document, Long revision, boolean lock) {
        return selectOne(tenant(tenant).eq("knowledge_id", knowledge).eq("document_id", document)
                .eq("target_revision", revision).last(lock ? "FOR UPDATE" : ""));
    }
    default boolean hasDocumentObservation(Long tenant, Long knowledge, Long document, boolean lock) {
        return selectOne(tenant(tenant).select("id").eq("knowledge_id", knowledge).eq("document_id", document)
                .eq("task_status", SUCCESS.name()).in("operation", "START_PARSE", "STOP_PARSE", "REPARSE_DOCUMENT")
                .and(w -> w.isNotNull("next_run_time").or().isNotNull("lease_token"))
                .last(lock ? "LIMIT 1 FOR UPDATE" : "LIMIT 1")) != null;
    }
    /** Fresh means a confirmed file mapping with no earlier potentially effective parse command on that mapping. */
    default boolean freshParseMapping(AiKnowledgeTaskDO t) {
        var bound = selectOne(tenant(t.getTenantId()).select("id").eq("knowledge_id",t.getKnowledgeId())
                .eq("document_id",t.getDocumentId()).eq("result_document_id",t.getRemoteDocumentId())
                .in("operation","UPLOAD_DOCUMENT","REPLACE_DOCUMENT").eq("task_status",SUCCESS.name())
                .lt("target_revision",t.getTargetRevision()).last("LIMIT 1 FOR UPDATE"));
        if (bound == null) return false;
        return selectOne(tenant(t.getTenantId()).select("id").eq("knowledge_id",t.getKnowledgeId())
                .eq("document_id",t.getDocumentId()).eq("remote_document_id",t.getRemoteDocumentId())
                .in("operation","START_PARSE","REPARSE_DOCUMENT","STOP_PARSE")
                .in("task_status",SUCCESS.name(),UNKNOWN.name(),RUNNING.name()).lt("target_revision",t.getTargetRevision())
                .last("LIMIT 1 FOR UPDATE")) == null;
    }

    /** Parse ACK is not a terminal observation; revision changes must not orphan its polling task. */
    default boolean hasParseObservation(Long tenant, Long knowledge) {
        return hasParseObservation(tenant, knowledge, true);
    }
    default boolean hasParseObservation(Long tenant, Long knowledge, boolean lock) {
        return selectOne(tenant(tenant).select("id").eq("knowledge_id", knowledge)
                .eq("task_status", SUCCESS.name()).in("operation", "START_PARSE", "STOP_PARSE", "REPARSE_DOCUMENT")
                .and(w -> w.isNotNull("next_run_time").or().isNotNull("lease_token"))
                .last(lock ? "LIMIT 1 FOR UPDATE" : "LIMIT 1")) != null;
    }

    @Select("""
            SELECT t.id FROM eai_knowledge_task t
            WHERE t.tenant_id = #{tenant} AND t.knowledge_id = #{knowledge} AND t.deleted = 0
              AND t.task_status = 'FAILED' AND t.operation IN ('UPDATE_DOCUMENT','START_PARSE','STOP_PARSE','REPARSE_DOCUMENT','DELETE_DOCUMENT','CREATE_CHUNK','UPDATE_CHUNK','DELETE_CHUNK','UPDATE_CHUNK_STATUS')
              AND EXISTS (SELECT 1 FROM eai_knowledge_document d WHERE d.tenant_id = t.tenant_id AND d.id = t.document_id
                  AND d.knowledge_id = t.knowledge_id AND d.revision = t.target_revision AND d.deleted = 0)
            LIMIT 1 FOR UPDATE
            """)
    Long currentFailedDocumentWrite(@Param("tenant") Long tenant, @Param("knowledge") Long knowledge);

    /** Includes failed/cancelled deletion intents: use their original task, never create a second delete. */
    default boolean hasDeleteIntent(Long tenant, Long knowledge, boolean lock) {
        return selectOne(tenant(tenant).select("id").eq("knowledge_id", knowledge).eq("operation", "DELETE_DATASET")
                .last(lock ? "LIMIT 1 FOR UPDATE" : "LIMIT 1")) != null;
    }
    @Select("<script>SELECT id FROM eai_knowledge_task WHERE tenant_id = #{tenant} AND knowledge_id = #{knowledge} AND document_id = #{document} AND deleted = 1 LIMIT 1"
            + "<if test='lock'> FOR UPDATE</if></script>")
    Long deletedDocumentHistory(@Param("tenant") Long tenant,@Param("knowledge") Long knowledge,@Param("document") Long document,@Param("lock") boolean lock);
    default List<AiKnowledgeTaskDO> history(Long tenant, Long knowledge, boolean lock) {
        return selectList(tenant(tenant).eq("knowledge_id", knowledge).orderByAsc("id").last(lock ? "FOR UPDATE" : ""));
    }
    @Select("<script>SELECT id FROM eai_knowledge_task WHERE tenant_id = #{tenant} AND knowledge_id = #{knowledge} AND deleted = 1 LIMIT 1"
            + "<if test='lock'> FOR UPDATE</if></script>")
    Long deletedHistory(@Param("tenant") Long tenant, @Param("knowledge") Long knowledge, @Param("lock") boolean lock);

    /** Only the current failed update's retained intent may be superseded, never an unknown write. */
    default AiKnowledgeTaskDO failedDatasetUpdate(Long tenant, Long knowledge, Long revision) {
        return failedDatasetUpdate(tenant, knowledge, revision, true);
    }
    default AiKnowledgeTaskDO failedDatasetUpdate(Long tenant, Long knowledge, Long revision, boolean lock) {
        return selectOne(tenant(tenant).eq("knowledge_id", knowledge).isNull("document_id")
                .eq("target_revision", revision).eq("operation", "UPDATE_DATASET").eq("task_status", FAILED.name())
                .last(lock ? "LIMIT 1 FOR UPDATE" : "LIMIT 1"));
    }

    /** Distinct commands must advance the target revision; same request key is handled separately. */
    default boolean hasTargetRevision(Long tenant, Long knowledge, Long document, Long revision) {
        var q = tenant(tenant).select("id").eq("knowledge_id", knowledge).ge("target_revision", revision);
        if (document == null) q.isNull("document_id"); else q.eq("document_id", document);
        return selectOne(q.last("LIMIT 1 FOR UPDATE")) != null;
    }
    /** Called under the config and knowledge locks after a newer dataset update is accepted. */
    default void cancelSupersededDatasetFailures(Long tenant, Long knowledge, Long revision) {
        update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<AiKnowledgeTaskDO>()
                .eq("tenant_id", tenant).eq("knowledge_id", knowledge).isNull("document_id")
                .eq("operation", "UPDATE_DATASET").eq("task_status", FAILED.name()).lt("target_revision", revision)
                .set("task_status", CANCELLED.name()).set("next_run_time", null).set("lease_token", null)
                .set("lease_until", null).set("finish_time", LocalDateTime.now())
                .set("error_code", "SUPERSEDED").set("error_message", "已由新修订的更新任务取代"));
    }
    default List<AiKnowledgeTaskDO> expiredWrites(Long tenant, LocalDateTime now) {
        return selectList(tenant(tenant).eq("task_status", RUNNING.name())
                .and(w -> w.isNull("lease_until").or().le("lease_until", now))
                .orderByAsc("lease_until", "id").last("LIMIT 32"));
    }
    default List<AiKnowledgeTaskDO> due(Long tenant, AiKnowledgeTaskStatus status, LocalDateTime now) {
        return selectList(tenant(tenant).eq("task_status", status.name()).le("next_run_time", now)
                .and(w -> w.isNull("lease_until").or().le("lease_until", now))
                .orderByAsc("next_run_time", "id").last("LIMIT 16"));
    }
}
