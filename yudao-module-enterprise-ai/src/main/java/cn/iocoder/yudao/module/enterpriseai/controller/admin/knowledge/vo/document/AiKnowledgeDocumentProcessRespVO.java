package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.document;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AiKnowledgeDocumentProcessRespVO(Long id, Long knowledgeId, Integer version, Long revision,
        Integer status, String syncStatus, String parseStatus, BigDecimal parseProgress, String parseMessage,
        String syncError, Integer chunkCount, LocalDateTime updateTime, boolean canParse, boolean canCancelParse,
        boolean canReprocess, boolean canPreview, boolean canDownload, boolean canDelete, boolean canManageChunks) {}
