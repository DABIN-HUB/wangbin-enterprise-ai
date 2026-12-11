package cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.AiRagflowConfigDO;
import org.apache.ibatis.annotations.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.stereotype.Component;

@Mapper
@Component("enterpriseAiRagflowConfigMapper")
public interface AiRagflowConfigMapper extends BaseMapperX<AiRagflowConfigDO> {
    String SUMMARY = "SELECT id, tenant_id, name, base_url, api_version, workspace_label, remote_owner_id, "
            + "connect_timeout_ms, read_timeout_ms, status, revision, update_time, "
            + "(encrypted_api_key IS NOT NULL AND encrypted_api_key <> '') AS has_key "
            + "FROM eai_ragflow_config WHERE tenant_id = #{tenantId} AND deleted = 0";
    @Select(SUMMARY)
    AiRagflowConfigDO summary(@Param("tenantId") Long tenantId);
    /** T08/T09 must acquire this same lock before writing references, task state or ownership evidence. */
    @Select(SUMMARY + " FOR UPDATE")
    AiRagflowConfigDO lockConfig(@Param("tenantId") Long tenantId);
    default AiRagflowConfigDO runtime(Long tenantId, Long id) {
        return selectOne(new QueryWrapper<AiRagflowConfigDO>().select("id", "tenant_id", "base_url", "api_version",
                "status", "revision", "remote_owner_id", "connect_timeout_ms", "read_timeout_ms", "encrypted_api_key")
                .eq("tenant_id", tenantId).eq("id", id));
    }
    @Select("SELECT id FROM eai_knowledge WHERE tenant_id = #{tenantId} AND ragflow_config_id = #{configId} AND deleted = 0 LIMIT 1")
    Long reference(@Param("tenantId") Long tenantId, @Param("configId") Long configId);
    @Select("SELECT id FROM eai_knowledge_task WHERE tenant_id = #{tenantId} AND config_id = #{configId} AND deleted = 0 "
            + "AND task_status NOT IN ('SUCCESS','CANCELLED') LIMIT 1")
    Long unresolvedTask(@Param("tenantId") Long tenantId, @Param("configId") Long configId);
    @Select("""
            <script>SELECT t.id FROM eai_knowledge_task t
            WHERE t.tenant_id = #{tenantId} AND t.config_id = #{configId} AND t.deleted = 0 AND t.document_id IS NOT NULL
              AND (t.task_status IN ('PENDING','RUNNING','UNKNOWN')
                OR t.chunk_count_pending = 1
                OR (t.task_status = 'SUCCESS' AND t.operation IN ('START_PARSE','STOP_PARSE','REPARSE_DOCUMENT')
                    AND (t.next_run_time IS NOT NULL OR t.lease_token IS NOT NULL))
                OR (t.task_status IN ('FAILED','CANCELLED') AND t.operation IN ('CLEANUP_REPLACED_DOCUMENT','UPDATE_DOCUMENT','START_PARSE','DELETE_DOCUMENT','CREATE_CHUNK','UPDATE_CHUNK','DELETE_CHUNK','UPDATE_CHUNK_STATUS')
                    AND EXISTS (SELECT 1 FROM eai_knowledge_document d WHERE d.tenant_id = t.tenant_id AND d.id = t.document_id
                        AND d.knowledge_id = t.knowledge_id AND d.revision = t.target_revision AND d.deleted = 0)))
            LIMIT 1 <if test='lock'>FOR UPDATE</if></script>
            """)
    Long pinnedDocumentTask(@Param("tenantId") Long tenantId, @Param("configId") Long configId, @Param("lock") boolean lock);
    @Select("SELECT ragflow_dataset_id FROM eai_knowledge WHERE tenant_id = #{tenantId} AND ragflow_config_id = #{configId} "
            + "AND deleted = 0 AND ragflow_dataset_id IS NOT NULL AND ragflow_dataset_id <> '' ORDER BY id LIMIT 1")
    String anchorDataset(@Param("tenantId") Long tenantId, @Param("configId") Long configId);
}
