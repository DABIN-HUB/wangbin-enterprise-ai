package cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo;

import cn.iocoder.yudao.module.enterpriseai.enums.session.AiAnswerModeEnum;

public record AiAgentCreateOptionsRespVO(Long defaultOwnerDeptId, AiAnswerModeEnum answerMode,
                                         boolean knowledgeEnabled, boolean toolEnabled,
                                         int contextMaxMessages, Integer contextTokenBudget) {}
