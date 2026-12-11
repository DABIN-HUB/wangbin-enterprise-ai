package cn.iocoder.yudao.module.enterpriseai.service.session.orchestration;

import cn.iocoder.yudao.module.enterpriseai.enums.session.AiIntentTypeEnum;
import java.util.Objects;

/** Internal decision, not an employee VO or a grant of access. Availability is not evidence. */
public record AiIntentPlan(AiIntentTypeEnum intentType, String rewrittenQuestion,
                           boolean needKnowledge, boolean needTool, Route route,
                           boolean knowledgeAvailable, boolean toolAvailable, boolean allowGeneralSupplement,
                           boolean fallback, boolean queryLimited, boolean modelCalled, Guidance guidance, Usage usage) {
    public enum Route { GUIDANCE, GENERAL, EVIDENCE_REQUIRED }
    public enum Guidance {
        GREETING("你好！请告诉我你想了解的问题。"),
        HELP("你可以直接提出问题、指定需要查询的资料，或要求总结、比较和解释。回答以当前可用资料和权限为准。");
        private final String text;
        Guidance(String text) { this.text = text; }
        public String text() { return text; }
    }
    /** Null means the provider did not report that count, not zero. */
    public record Usage(Long inputTokens, Long outputTokens, Long totalTokens) {
        public Usage {
            if (inputTokens != null && inputTokens < 0 || outputTokens != null && outputTokens < 0
                    || totalTokens != null && totalTokens < 0) throw new IllegalArgumentException("Invalid planning usage");
        }
    }
    public AiIntentPlan {
        Objects.requireNonNull(intentType); Objects.requireNonNull(route);
        if (rewrittenQuestion == null || rewrittenQuestion.isBlank() || rewrittenQuestion.length() > 4096
                || (route == Route.GUIDANCE) != (guidance != null)
                || (route == Route.EVIDENCE_REQUIRED) != (needKnowledge || needTool)
                || route != Route.EVIDENCE_REQUIRED && intentType != AiIntentTypeEnum.GENERAL_CHAT
                || route == Route.EVIDENCE_REQUIRED && intentType == AiIntentTypeEnum.GENERAL_CHAT
                || route != Route.EVIDENCE_REQUIRED && allowGeneralSupplement
                || fallback && route != Route.EVIDENCE_REQUIRED || usage != null && !modelCalled
                || route == Route.GUIDANCE && modelCalled || route == Route.GENERAL && !modelCalled)
            throw new IllegalArgumentException("Invalid intent plan");
    }
}
