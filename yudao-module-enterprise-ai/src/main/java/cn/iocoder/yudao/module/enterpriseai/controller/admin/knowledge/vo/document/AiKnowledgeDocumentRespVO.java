package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.document;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

public record AiKnowledgeDocumentRespVO(Long id, Long knowledgeId, String name, String fileType, Long fileSize, String mimeType,
        Integer version, Long revision, Integer status, String syncStatus, String parseStatus, BigDecimal parseProgress,
        Integer chunkCount, String parseMessage, String syncError, Map<String,Object> metadata, String parserType,
        Map<String,Object> parserConfig, LocalDateTime createTime, LocalDateTime updateTime, Set<String> capabilities,
        boolean canUpdate, boolean canReplace, boolean canRetryUpload, boolean canViewTasks,
        boolean canParse, boolean canCancelParse, boolean canReprocess,
        boolean canPreview, boolean canDownload, boolean canDelete, boolean canManageChunks) {}
