package cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo;

import java.util.List;

/** Employee directory: no administrative configuration or resource identifiers. */
public record AiAgentUseRespVO(Long id, String name, String avatar, String description, String category,
        String welcomeMessage, List<String> presetQuestions, String answerMode, String modelName) {}
