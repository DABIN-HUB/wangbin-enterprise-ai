package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.document;

import java.util.List;

public record AiKnowledgeDocumentUploadPolicyRespVO(List<String> extensions, long maxFileBytes, long maxBatchBytes, int maxFiles) {}
