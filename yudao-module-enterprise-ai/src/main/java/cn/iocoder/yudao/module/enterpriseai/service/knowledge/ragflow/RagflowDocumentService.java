package cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow;

import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowClient;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.List;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskOperation.*;

/** Each stage makes one remote mutation; the coordinator atomically commits the mapping and next intent. */
@Configuration(proxyBeanMethods = false)
public class RagflowDocumentService {
    @Bean
    AiKnowledgeTaskHandler enterpriseAiUploadDocumentHandler(RagflowClient client, AiKnowledgeDocumentMapper mapper) {
        return fileHandler(UPLOAD_DOCUMENT, client, mapper);
    }

    @Bean
    AiKnowledgeTaskHandler enterpriseAiReplaceDocumentHandler(RagflowClient client, AiKnowledgeDocumentMapper mapper) {
        return fileHandler(REPLACE_DOCUMENT, client, mapper);
    }

    private AiKnowledgeTaskHandler fileHandler(AiKnowledgeTaskOperation op, RagflowClient client, AiKnowledgeDocumentMapper mapper) {
        return new AiKnowledgeTaskHandler() {
            @Override public AiKnowledgeTaskOperation operation() { return op; }
            @Override public Result write(Execution execution, AiKnowledgeTaskService.Upload upload) {
                var target = execution.target();
                var row = target.document();
                String name = op == REPLACE_DOCUMENT ? row.getPendingName() : row.getName();
                Long length = op == REPLACE_DOCUMENT ? row.getPendingFileSize() : row.getFileSize();
                if (upload == null || name == null || !Objects.equals(length, upload.length())) throw exception(TASK_CONFLICT);
                return Result.document(client.uploadDocument(execution.connection(), target.task().getRemoteDatasetId(), name,
                        upload.length(), upload.stream()));
            }
            @Override public void commit(Target target, Result result) {
                var row = target.document();
                // RAGFlow may disambiguate a duplicate filename. Its exact dataset/document association and ID
                // are verified by the coordinator; the selected file's logical name is the local business intent.
                if (result.document() == null) throw exception(SYNC_UNKNOWN);
                var update = guard(target).set("ragflow_document_id", result.document().id());
                if (op == REPLACE_DOCUMENT) {
                    update.set("version", Math.incrementExact(row.getVersion())).set("name", row.getPendingName())
                            .set("file_type", row.getPendingFileType()).set("file_size", row.getPendingFileSize())
                            .set("mime_type", row.getPendingMimeType()).set("pending_name", null).set("pending_file_type", null)
                            .set("pending_file_size", null).set("pending_mime_type", null);
                }
                if (mapper.update(null, update) != 1) throw exception(TASK_CONFLICT);
            }
        };
    }

    @Bean
    AiKnowledgeTaskHandler enterpriseAiCleanupReplacedDocumentHandler(RagflowClient client, AiKnowledgeTaskMapper tasks,
                                                                        AiKnowledgeDocumentMapper documents) {
        return new AiKnowledgeTaskHandler() {
            @Override public AiKnowledgeTaskOperation operation() { return CLEANUP_REPLACED_DOCUMENT; }
            @Override public Result write(Execution execution, AiKnowledgeTaskService.Upload upload) {
                var target = execution.target(); var task = target.task();
                AiKnowledgeTaskDO prior = tasks.find(task.getTenantId(), task.getSourceTaskId());
                // The coordinator validated the predecessor under locks before the lease; only its exact old ID is eligible.
                if (prior == null || prior.getOperation() != REPLACE_DOCUMENT || prior.getTaskStatus() != AiKnowledgeTaskStatus.SUCCESS
                        || !Objects.equals(prior.getKnowledgeId(), task.getKnowledgeId()) || !Objects.equals(prior.getDocumentId(), task.getDocumentId())
                        || !Objects.equals(prior.getRemoteDatasetId(), task.getRemoteDatasetId())
                        || !Objects.equals(prior.getResultDocumentId(), task.getRemoteDocumentId())
                        || prior.getRemoteDocumentId() == null || Objects.equals(prior.getRemoteDocumentId(), task.getRemoteDocumentId())
                        || documents.selectCount(new QueryWrapper<AiKnowledgeDocumentDO>().eq("tenant_id", task.getTenantId())
                        .eq("knowledge_id", task.getKnowledgeId()).eq("ragflow_document_id", prior.getRemoteDocumentId())) != 0) {
                    throw new cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowClientException(
                            cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowClientException.Kind.INVALID_REQUEST, false);
                }
                client.deleteDocument(execution.connection(), task.getRemoteDatasetId(), prior.getRemoteDocumentId());
                return Result.ack();
            }
            @Override public void commit(Target target, Result result) { /* Exact old-ID cleanup; current mapping remains unchanged. */ }
        };
    }

    @Bean
    AiKnowledgeTaskHandler enterpriseAiUpdateDocumentHandler(RagflowClient client) {
        return new AiKnowledgeTaskHandler() {
            @Override public AiKnowledgeTaskOperation operation() { return UPDATE_DOCUMENT; }
            @Override public Result write(Execution execution, AiKnowledgeTaskService.Upload upload) {
                var target = execution.target(); var row = target.document(); var task = target.task();
                var result = client.updateDocument(execution.connection(), task.getRemoteDatasetId(), task.getRemoteDocumentId(),
                        row.getName(), row.getMetadata(), row.getRagflowParserType(), row.getRagflowParserConfig(), Objects.equals(row.getStatus(), 0));
                // PATCH response pins the actual document; never imply parser/metadata reset where transport omits empty overrides.
                if (result == null || !Objects.equals(row.getName(), result.name()) || !Objects.equals(Objects.equals(row.getStatus(), 0), result.enabled())) {
                    throw exception(SYNC_UNKNOWN);
                }
                return Result.document(result);
            }
            @Override public void commit(Target target, Result result) { /* Business intent remains on the revisioned row. */ }
        };
    }

    @Bean
    AiKnowledgeTaskHandler enterpriseAiDeleteDocumentHandler(RagflowClient client,AiKnowledgeDocumentMapper mapper) {
        return new AiKnowledgeTaskHandler() {
            @Override public AiKnowledgeTaskOperation operation() { return DELETE_DOCUMENT; }
            @Override public Result write(Execution execution,AiKnowledgeTaskService.Upload upload) {
                var t=execution.target().task();
                client.deleteDocument(execution.connection(),t.getRemoteDatasetId(),t.getRemoteDocumentId());
                return Result.ack();
            }
            @Override public void commit(Target target,Result result) {
                var t=target.task(); var d=target.document();
                if(mapper.delete(new QueryWrapper<AiKnowledgeDocumentDO>().eq("tenant_id",t.getTenantId()).eq("knowledge_id",t.getKnowledgeId())
                        .eq("id",d.getId()).eq("revision",t.getTargetRevision()).eq("version",d.getVersion()).eq("ragflow_document_id",t.getRemoteDocumentId()).eq("status",1))!=1) throw exception(TASK_CONFLICT);
            }
        };
    }

    @Bean
    AiKnowledgeTaskHandler enterpriseAiStartParseHandler(RagflowClient client) {
        return parseHandler(START_PARSE, client);
    }

    @Bean
    AiKnowledgeTaskHandler enterpriseAiReparseDocumentHandler(RagflowClient client) {
        return parseHandler(REPARSE_DOCUMENT, client);
    }

    @Bean
    AiKnowledgeTaskHandler enterpriseAiStopParseHandler(RagflowClient client) {
        return parseHandler(STOP_PARSE, client);
    }

    private AiKnowledgeTaskHandler parseHandler(AiKnowledgeTaskOperation op, RagflowClient client) {
        return new AiKnowledgeTaskHandler() {
            @Override public AiKnowledgeTaskOperation operation() { return op; }
            @Override public Result write(Execution execution, AiKnowledgeTaskService.Upload upload) {
                var task = execution.target().task();
                if (op == STOP_PARSE) client.stopParse(execution.connection(), task.getRemoteDatasetId(), List.of(task.getRemoteDocumentId()));
                else client.startParse(execution.connection(), task.getRemoteDatasetId(), List.of(task.getRemoteDocumentId()));
                return Result.ack();
            }
            @Override public void commit(Target target, Result result) { /* Coordinator persists ACK and exact-ID observation. */ }
        };
    }

    private static UpdateWrapper<AiKnowledgeDocumentDO> guard(AiKnowledgeTaskHandler.Target target) {
        var row = target.document(); var task = target.task();
        var update = new UpdateWrapper<AiKnowledgeDocumentDO>().eq("tenant_id", task.getTenantId()).eq("knowledge_id", task.getKnowledgeId())
                .eq("id", row.getId()).eq("revision", task.getTargetRevision()).eq("version", row.getVersion());
        return task.getRemoteDocumentId() == null ? update.isNull("ragflow_document_id") : update.eq("ragflow_document_id", task.getRemoteDocumentId());
    }
}
