package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.knowledge;

import java.util.Set;

/** Minimal document-access directory; not a library management/configuration response. */
public record AiKnowledgeDocumentAccessRespVO(Long id, String name, Integer status, String syncStatus,
                                              Set<String> capabilities) { }
