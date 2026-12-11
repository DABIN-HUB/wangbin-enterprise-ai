package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.document;

import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskStatus;

public record AiKnowledgeDocumentUploadRespVO(String name, Long documentId, Long taskId, AiKnowledgeTaskStatus status, String error) {}
