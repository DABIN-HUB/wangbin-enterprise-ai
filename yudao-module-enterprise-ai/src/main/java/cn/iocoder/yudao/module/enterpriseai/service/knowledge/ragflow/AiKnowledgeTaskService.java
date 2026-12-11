package cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.task.*;
import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.*;
import cn.iocoder.yudao.module.enterpriseai.service.permission.AiAccessContext;

import java.io.InputStream;

public interface AiKnowledgeTaskService {
    record Request(Long knowledgeId, Long documentId, Long configId, Long configRevision, Long targetRevision,
                   AiKnowledgeTaskOperation operation, String requestKey, AiKnowledgeTaskMeta metadata) {}
    /** Synchronous only. Caller owns and closes the stream; it is never persisted nor enqueued. */
    record Upload(InputStream stream, long length, String sha256, RagflowChunkService.Content chunk) {
        public Upload(InputStream stream, long length, String sha256) { this(stream, length, sha256, null); }
        public static Upload chunk(RagflowChunkService.Content content) { return new Upload(null, 0, null, content); }
        @Override public String toString() { return "Upload[redacted]"; }
    }

    /** Join the business transaction, after config -> knowledge -> document locks, revision/local intent and initial ACL.
     * Same immutable request returns the same ID; distinct commands require a newer target revision. The supplied file
     * digest/length must be computed from the selected file by the business caller. No network calls here.
     * REPLACE_DOCUMENT pins the old content version until its new mapping commits; REPARSE_DOCUMENT pins the newly
     * accepted parse version. Caller must not mutate an existing accepted intent under the same revision.
     */
    Long enqueue(AiAccessContext actor, Request request);
    /** After commit only. Same durable claim/finish path as the worker. Missing handler fails closed. */
    AiKnowledgeTaskStatus dispatch(Long id, Upload upload);
    /** Bounded, tenant-local expired-write recovery, scheduled writes, reconciliation and parse observation. */
    String sync();
    PageResult<AiKnowledgeTaskRespVO> page(AiKnowledgeTaskPageReqVO request);
    /** Accept a retry, not a remote completion. Identity comes from the current authenticated user. */
    void retry(Long id);
}
