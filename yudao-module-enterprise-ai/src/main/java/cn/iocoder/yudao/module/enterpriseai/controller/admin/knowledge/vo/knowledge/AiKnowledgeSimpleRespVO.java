package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.knowledge;

import java.util.Set;

public record AiKnowledgeSimpleRespVO(Long id, String name, Integer status, String syncStatus,
                                      Set<String> capabilities) {}
