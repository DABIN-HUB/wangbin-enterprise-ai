package cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow;

import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.AiKnowledgeDO;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.agent.AiAgentKnowledgeMapper;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.permission.AiKnowledgeAclMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskOperation;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowClient;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowConnection;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.dto.RagflowDatasetDTO;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskOperation.*;

/** Dataset operations use the T08 claim/commit protocol, never an independent remote write path. */
@Configuration(proxyBeanMethods = false)
public class RagflowDatasetService {
    @Bean
    AiKnowledgeTaskHandler enterpriseAiCreateDatasetHandler(RagflowClient client, AiKnowledgeMapper mapper) {
        return new AiKnowledgeTaskHandler() {
            @Override public AiKnowledgeTaskOperation operation() { return CREATE_DATASET; }
            @Override public Result write(Execution execution, AiKnowledgeTaskService.Upload upload) {
                AiKnowledgeDO row = execution.target().knowledge();
                RagflowDatasetDTO dataset = client.createDataset(execution.connection(), row.getName(),
                        row.getRagflowEmbeddingModel(), row.getRagflowParserType(), row.getRagflowParserConfig());
                verifyCreate(row, dataset);
                return Result.dataset(dataset);
            }
            @Override public void commit(Target target, Result result) {
                AiKnowledgeDO row = target.knowledge();
                verifyCreate(row, result.dataset());
                if (mapper.update(null, new UpdateWrapper<AiKnowledgeDO>().eq("tenant_id", row.getTenantId())
                        .eq("id", row.getId()).eq("ragflow_config_id", target.task().getConfigId())
                        .eq("revision", target.task().getTargetRevision()).isNull("ragflow_dataset_id")
                        .set("ragflow_dataset_id", result.dataset().id())) != 1) throw exception(TASK_CONFLICT);
            }
        };
    }

    @Bean
    AiKnowledgeTaskHandler enterpriseAiUpdateDatasetHandler(RagflowClient client) {
        return new AiKnowledgeTaskHandler() {
            @Override public AiKnowledgeTaskOperation operation() { return UPDATE_DATASET; }
            @Override public void preflight(Execution execution, String remoteOwnerId) {
                String id = execution.target().task().getRemoteDatasetId();
                RagflowConnection connection = embeddingPreflightConnection(execution.connection());
                var response = client.listDatasets(connection, id, 1, 1);
                if (response == null || response.total() != 1 || response.rows().size() != 1) throw exception(EMBEDDING_CHANGE_NOT_ALLOWED);
                RagflowDatasetDTO dataset = response.rows().getFirst();
                if (dataset == null || id == null || !id.equals(dataset.id()) || !"me".equals(dataset.permission())
                        || remoteOwnerId == null || !remoteOwnerId.equals(dataset.tenantId())
                        || !Integer.valueOf(0).equals(dataset.documentCount()) || !Integer.valueOf(0).equals(dataset.chunkCount())) {
                    throw exception(EMBEDDING_CHANGE_NOT_ALLOWED);
                }
            }
            @Override public Result write(Execution execution, AiKnowledgeTaskService.Upload upload) {
                AiKnowledgeDO row = execution.target().knowledge();
                var task = execution.target().task();
                if (Boolean.TRUE.equals(task.getRequestMeta().embeddingChange())) {
                    if (!RagflowParserConfigService.validEmbedding(row.getRagflowEmbeddingModel())) throw exception(KNOWLEDGE_CONFIG_INVALID);
                    client.updateDataset(execution.connection(), task.getRemoteDatasetId(), row.getName(), null,
                            row.getRagflowParserType(), row.getRagflowParserConfig(), row.getRagflowEmbeddingModel());
                } else {
                    client.updateDataset(execution.connection(), task.getRemoteDatasetId(),
                            row.getName(), null, row.getRagflowParserType(), row.getRagflowParserConfig());
                }
                return Result.ack();
            }
            @Override public void commit(Target target, Result result) {
                // Existing mapping and revision are rechecked by T08; no local mapping rewrite.
                if (result.dataset() != null || result.document() != null) throw exception(SYNC_UNKNOWN);
            }
            // Exact-ID DTO lacks parser_config; cannot prove the whole update after a lost ACK.
        };
    }

    @Bean
    AiKnowledgeTaskHandler enterpriseAiDeleteDatasetHandler(RagflowClient client, AiKnowledgeMapper mapper,
            AiKnowledgeDocumentMapper documents, AiAgentKnowledgeMapper bindings, AiKnowledgeAclMapper acls, AiKnowledgeTaskMapper tasks) {
        return new AiKnowledgeTaskHandler() {
            @Override public AiKnowledgeTaskOperation operation() { return DELETE_DATASET; }
            @Override public Result write(Execution execution, AiKnowledgeTaskService.Upload upload) {
                // Only the exact mapped ID pinned by the coordinator. Client fixes delete_all=false.
                client.deleteDataset(execution.connection(), execution.target().task().getRemoteDatasetId());
                return Result.ack();
            }
            @Override public void commit(Target target, Result result) {
                AiKnowledgeDO row = target.knowledge();
                var task = target.task();
                Long tenant = task.getTenantId(), id = task.getKnowledgeId();
                if (result == null || result.dataset() != null || result.document() != null
                        || !Objects.equals(row.getStatus(), 1) || !"DELETING".equals(row.getSyncStatus())
                        || bindings.hasActiveBinding(tenant, id, true) || documents.hasUnresolvedParse(tenant, id, true)
                        || tasks.hasActive(tenant, id, task.getId(), true) || tasks.hasParseObservation(tenant, id)) throw exception(SYNC_UNKNOWN);
                // Parent lock serializes ACL writers and all future T18 binding/document writes.
                bindings.closeBindings(tenant, id);
                acls.closeGrants(tenant, id);
                documents.deleteForKnowledge(tenant, id);
                if (mapper.delete(new QueryWrapper<AiKnowledgeDO>().eq("tenant_id", tenant).eq("id", id)
                        .eq("revision", task.getTargetRevision()).eq("status", 1).eq("ragflow_dataset_id", task.getRemoteDatasetId())) != 1) {
                    throw exception(TASK_CONFLICT);
                }
            }
            // Absence from a dataset list is not proof of deletion. Never reconcile/replay an UNKNOWN DELETE.
        };
    }

    static RagflowConnection embeddingPreflightConnection(RagflowConnection c) {
        return new RagflowConnection(c.tenantId(), c.configId(), c.revision(), c.baseUrl(), c.apiVersion(), c.apiKey(),
                Math.min(c.connectTimeoutMs(), 10_000), Math.min(c.readTimeoutMs(), 30_000));
    }

    private static void verifyCreate(AiKnowledgeDO row, RagflowDatasetDTO dataset) {
        if (dataset == null || !Objects.equals(row.getName(), dataset.name())
                || !Objects.equals(row.getRagflowEmbeddingModel(), dataset.embeddingModel())
                || !Objects.equals(row.getRagflowParserType(), dataset.parserId())) throw exception(SYNC_UNKNOWN);
        // T08 additionally validates identity, private permission and configured owner within the result transaction.
    }
}
