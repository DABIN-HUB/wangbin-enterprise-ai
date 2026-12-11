package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.task;

import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.*;
import java.time.LocalDateTime;

/** Deliberate management projection, never serialize the task row. */
public record AiKnowledgeTaskRespVO(Long id, Long knowledgeId, Long documentId, AiKnowledgeTaskOperation operation,
        AiKnowledgeTaskStatus status, Integer retryCount, LocalDateTime nextRunTime, LocalDateTime finishTime,
        LocalDateTime createTime, String errorCode, String errorMessage, boolean canRetry, String retryMode, boolean chunkCountPending) {}
