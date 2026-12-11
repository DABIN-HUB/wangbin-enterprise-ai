package cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo;

public record AiAgentKnowledgeBindableRespVO(Long knowledgeId, String name, Integer knowledgeStatus,
                                             String syncStatus, boolean bindable, String reason) {}
