package cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow;

import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskOperation;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowConnection;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.dto.*;
import cn.iocoder.yudao.module.enterpriseai.service.permission.AiAccessContext;

/** Internal, one concrete Spring bean per delivered operation. No dynamic handler name or generic HTTP endpoint.
 * Write must perform at most one bounded side-effecting RAGFlow request and no local writes.
 * Multi-step operations need separate durable stages, not hidden calls under one lease.
 * Commit is local-only, in the coordinator's locked result transaction; throw on any failed business write.
 */
public interface AiKnowledgeTaskHandler {
    AiKnowledgeTaskOperation operation();

    record Target(AiAccessContext actor, AiKnowledgeTaskDO task, AiKnowledgeDO knowledge, AiKnowledgeDocumentDO document) {}
    record Execution(Target target, RagflowConnection connection) {}
    record Result(RagflowDatasetDTO dataset, RagflowDocumentDTO document) {
        public static Result ack() { return new Result(null, null); }
        public static Result dataset(RagflowDatasetDTO dataset) { return new Result(dataset, null); }
        public static Result document(RagflowDocumentDTO document) { return new Result(null, document); }
    }
    /** Exact-ID observation only. Null row indicates no authoritative proof of presence, not proof of deletion. */
    record Observation(RagflowDatasetDTO dataset, RagflowDocumentDTO document, Integer chunkCount) {
        public Observation(RagflowDatasetDTO dataset, RagflowDocumentDTO document) { this(dataset, document, null); }
    }

    /** Optional bounded, read-only preflight, invoked only for a marked embedding update. */
    default void preflight(Execution execution, String remoteOwnerId) {
        throw new IllegalStateException("Unsupported preflight");
    }
    Result write(Execution execution, AiKnowledgeTaskService.Upload upload);
    void commit(Target target, Result result);

    /** Opt in only when the operation has sufficient proof in this exact-ID response. */
    default boolean supportsReconciliation() { return false; }
    /** Pure proof evaluation; no IO. Null leaves the task UNKNOWN, never replays the write. */
    default Result reconcile(Target target, Observation observation) { return null; }
}
