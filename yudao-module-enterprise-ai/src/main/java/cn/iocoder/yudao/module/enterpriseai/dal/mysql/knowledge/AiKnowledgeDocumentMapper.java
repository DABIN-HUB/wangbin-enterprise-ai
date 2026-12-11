package cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.AiKnowledgeDocumentDO;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.knowledge.AiKnowledgeStatisticsRespVO;
import org.apache.ibatis.annotations.*;
import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Component;

@Mapper
@Component("enterpriseAiKnowledgeDocumentMapper")
public interface AiKnowledgeDocumentMapper extends BaseMapperX<AiKnowledgeDocumentDO> {
    /** Retrieval-only projection. Current successful intent and exact mapping must agree with the document.
     * Use a bounded keyset read (or exact accepted IDs during reauthorization); no locks or remote IO. */
    default List<AiKnowledgeDocumentDO> retrievalDocuments(Long tenant, Long knowledge, Long config,
            String dataset, long after, int limit, Collection<Long> acceptedIds) {
        if (limit < 1 || limit > 4096 + 1 || acceptedIds != null && acceptedIds.isEmpty()) return List.of();
        var q = new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<AiKnowledgeDocumentDO>()
                .select("id", "name", "ragflow_document_id", "version", "revision")
                .eq("tenant_id", tenant).eq("knowledge_id", knowledge).eq("status", 0)
                .eq("sync_status", "READY").eq("parse_status", "SUCCESS").gt("id", after)
                .gt("version", 0).ge("revision", 0)
                .isNull("pending_name").isNull("pending_file_type").isNull("pending_file_size").isNull("pending_mime_type")
                .apply("ragflow_document_id REGEXP '^[A-Za-z0-9_-]{1,128}$'");
        if (acceptedIds != null) q.in("id", acceptedIds);
        // Same task fence as stableParseIntent: successful current parse/update/chunk write, exact version and mapping.
        q.apply("""
                EXISTS (SELECT 1 FROM eai_knowledge_task t
                    WHERE t.tenant_id=eai_knowledge_document.tenant_id AND t.knowledge_id=eai_knowledge_document.knowledge_id
                      AND t.document_id=eai_knowledge_document.id AND t.target_revision=eai_knowledge_document.revision
                      AND t.deleted=0 AND t.config_id={0} AND t.remote_dataset_id={1}
                      AND t.remote_document_id=eai_knowledge_document.ragflow_document_id
                      AND t.task_status='SUCCESS' AND t.next_run_time IS NULL AND t.lease_token IS NULL
                      AND COALESCE(t.chunk_count_pending,0)=0
                      AND JSON_TYPE(JSON_EXTRACT(t.request_meta,'$.documentVersion'))='INTEGER'
                      AND CAST(JSON_UNQUOTE(JSON_EXTRACT(t.request_meta,'$.documentVersion')) AS SIGNED)
                          + CASE WHEN t.operation IN ('CREATE_CHUNK','UPDATE_CHUNK','DELETE_CHUNK','UPDATE_CHUNK_STATUS') THEN 1 ELSE 0 END
                          =eai_knowledge_document.version
                      AND t.operation IN ('UPDATE_DOCUMENT','START_PARSE','STOP_PARSE','REPARSE_DOCUMENT',
                          'CREATE_CHUNK','UPDATE_CHUNK','DELETE_CHUNK','UPDATE_CHUNK_STATUS'))
                """, config, dataset);
        q.apply("""
                NOT EXISTS (SELECT 1 FROM eai_knowledge_task t WHERE t.tenant_id=eai_knowledge_document.tenant_id
                    AND t.knowledge_id=eai_knowledge_document.knowledge_id AND t.document_id=eai_knowledge_document.id
                    AND t.deleted=0 AND (t.operation='DELETE_DOCUMENT' OR t.task_status IN ('PENDING','RUNNING','UNKNOWN')
                        OR t.chunk_count_pending=1 OR (t.task_status IN ('FAILED','CANCELLED') AND t.source_task_id IS NOT NULL
                            AND t.operation IN ('CLEANUP_REPLACED_DOCUMENT','UPDATE_DOCUMENT'))
                        OR (t.task_status='SUCCESS' AND t.operation IN ('START_PARSE','STOP_PARSE','REPARSE_DOCUMENT')
                            AND (t.next_run_time IS NOT NULL OR t.lease_token IS NOT NULL))))
                """);
        return selectList(q.orderByAsc("id").last("LIMIT " + limit));
    }

    /** Bounded current read under config -> knowledge locks; logical deletion is handled by MyBatis-Plus. */
    default boolean hasDocuments(Long tenant, Long knowledge) {
        return selectOne(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<AiKnowledgeDocumentDO>()
                .select("id").eq("tenant_id", tenant).eq("knowledge_id", knowledge).last("LIMIT 1 FOR UPDATE")) != null;
    }

    default boolean hasUnresolvedParse(Long tenant, Long knowledge) {
        return hasUnresolvedParse(tenant, knowledge, true);
    }
    default boolean hasUnresolvedParse(Long tenant, Long knowledge, boolean lock) {
        return selectOne(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<AiKnowledgeDocumentDO>()
                .select("id").eq("tenant_id", tenant).eq("knowledge_id", knowledge)
                .and(w -> w.in("parse_status", "QUEUED", "RUNNING", "UNKNOWN").or().eq("sync_status", "UNKNOWN")
                        .or().notIn("parse_status", "PENDING", "SUCCESS", "FAILED", "CANCELLED"))
                .last(lock ? "LIMIT 1 FOR UPDATE" : "LIMIT 1")) != null;
    }

    /** Even a previously logically deleted document is evidence against never-created cleanup. */
    @Select("<script>SELECT id FROM eai_knowledge_document WHERE tenant_id = #{tenant} AND knowledge_id = #{knowledge} LIMIT 1"
            + "<if test='lock'> FOR UPDATE</if></script>")
    Long historicalDocument(@Param("tenant") Long tenant, @Param("knowledge") Long knowledge, @Param("lock") boolean lock);

    default void deleteForKnowledge(Long tenant, Long knowledge) {
        delete(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<AiKnowledgeDocumentDO>()
                .eq("tenant_id", tenant).eq("knowledge_id", knowledge));
    }

    /** Only caller-authorized nonempty library IDs. CASE is exhaustive and mutually exclusive. */
    @Select("""
            <script>
            SELECT knowledge_id, COUNT(*) AS document_count,
              SUM(CASE WHEN bucket = 'SUCCESS' THEN 1 ELSE 0 END) AS success_count,
              SUM(CASE WHEN bucket = 'PARSING' THEN 1 ELSE 0 END) AS parsing_count,
              SUM(CASE WHEN bucket = 'FAILED' THEN 1 ELSE 0 END) AS failed_count,
              SUM(CASE WHEN bucket = 'PENDING' THEN 1 ELSE 0 END) AS pending_count,
              SUM(CASE WHEN bucket = 'CANCELLED' THEN 1 ELSE 0 END) AS cancelled_count,
              SUM(CASE WHEN bucket = 'UNKNOWN' THEN 1 ELSE 0 END) AS unknown_count,
              SUM(COALESCE(chunk_count, 0)) AS chunk_count
            FROM (
              SELECT knowledge_id, chunk_count, CASE
                WHEN sync_status = 'UNKNOWN' OR parse_status = 'UNKNOWN' THEN 'UNKNOWN'
                WHEN sync_status = 'FAILED' OR parse_status = 'FAILED' THEN 'FAILED'
                WHEN parse_status IN ('QUEUED', 'RUNNING') THEN 'PARSING'
                WHEN sync_status = 'READY' AND parse_status = 'SUCCESS'
                  AND ragflow_document_id IS NOT NULL AND ragflow_document_id != '' THEN 'SUCCESS'
                WHEN parse_status = 'CANCELLED' THEN 'CANCELLED'
                ELSE 'PENDING' END AS bucket
              FROM eai_knowledge_document WHERE tenant_id = #{tenant} AND deleted = 0
                AND knowledge_id IN
                <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            ) AS registered GROUP BY knowledge_id
            </script>
            """)
    @ConstructorArgs({
            @Arg(column = "knowledge_id", javaType = Long.class),
            @Arg(column = "document_count", javaType = long.class),
            @Arg(column = "success_count", javaType = long.class),
            @Arg(column = "parsing_count", javaType = long.class),
            @Arg(column = "failed_count", javaType = long.class),
            @Arg(column = "pending_count", javaType = long.class),
            @Arg(column = "cancelled_count", javaType = long.class),
            @Arg(column = "unknown_count", javaType = long.class),
            @Arg(column = "chunk_count", javaType = long.class)
    })
    List<AiKnowledgeStatisticsRespVO> statistics(@Param("tenant") Long tenant, @Param("ids") Collection<Long> ids);
}
