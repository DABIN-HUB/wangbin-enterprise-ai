package cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo;

import cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowRetrievalConfig;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/** Authorized management projection. Never serializes a model provider entity or credentials. */
public record AiAgentRespVO(Long id, String code, String name, String avatar, String description, String category,
        Integer sort, Long ownerDeptId, String ownerDeptName, Long userId, String userName,
        Long providerId, String providerName, Long modelId, String modelName,
        boolean modelAvailable, Boolean modelSupportsStreaming, Boolean modelSupportsTools,
        Integer modelContextTokenLimit, Integer modelMaxTokens, String modelUnavailableReason,
        String systemPrompt, String welcomeMessage, List<String> presetQuestions, Double temperature,
        Integer maxTokens, Integer contextMaxMessages, Integer contextTokenBudget, String answerMode,
        Boolean knowledgeEnabled, RagflowRetrievalConfig retrievalConfig, Boolean toolEnabled,
        Integer status, Long revision, LocalDateTime createTime, LocalDateTime updateTime,
        Set<String> capabilities, boolean canUpdate, boolean canDelete, boolean canDisable,
        boolean canPublish, String publishUnavailableReason, boolean canGrant) {}
