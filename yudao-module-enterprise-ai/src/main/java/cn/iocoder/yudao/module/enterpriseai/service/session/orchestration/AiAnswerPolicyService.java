package cn.iocoder.yudao.module.enterpriseai.service.session.orchestration;

import cn.iocoder.yudao.module.enterpriseai.enums.session.AiAnswerModeEnum;
import cn.iocoder.yudao.module.enterpriseai.enums.session.AiIntentTypeEnum;
import cn.iocoder.yudao.module.enterpriseai.service.session.orchestration.AiIntentPlan.*;
import org.springframework.stereotype.Service;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import static cn.iocoder.yudao.module.enterpriseai.enums.session.AiIntentTypeEnum.*;

/** Deterministic policy: positive evidence requirements cannot be vetoed by model flags or empty scopes. */
@Service
public class AiAnswerPolicyService {
    private static final Set<String> GREETINGS = Set.of("你好", "您好", "早上好", "晚上好", "hello", "hi", "hey");
    private static final Set<String> HELP = Set.of("怎么使用", "如何使用", "怎么使用你", "如何使用你", "你能做什么", "help", "how do i use you", "what can you do");
    // Conservative disqualifiers, NOT a finite taxonomy of enterprise systems or an independent intent classifier.
    private static final Pattern CONTEXT_OR_DATA = Pattern.compile(
            "我们|我司|本公司|公司|企业|内部|资料|文档|文件|业务|数据|记录|报表|台账|查询|统计|总结|比较|刚才|之前|上面|上述|这个|那个|这些|那些|它|该|继续|" +
            "\\b(?:our|my|company|enterprise|internal|record[s]?|report[s]?|document[s]?|data|database|policy|policies|actual|current|latest|previous|above|this|that|these|those|it|them|compare|summari[sz]e|continue)\\b",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    Guidance guidance(String original) {
        String normalized = original.strip().toLowerCase(Locale.ROOT).replaceFirst("[!！?？。.,，]+$", "").strip();
        if (GREETINGS.contains(normalized)) return Guidance.GREETING;
        if (HELP.contains(normalized)) return Guidance.HELP;
        return null;
    }
    AiIntentPlan decide(AiAnswerModeEnum mode, String original, AiQueryRewriteService.Rewrite rewrite,
                        AiQueryRewriteService.Proposal model, boolean contextual, boolean historyToolDependency,
                        boolean knowledgeAvailable, boolean toolAvailable, boolean modelCalled, Guidance guidance, Usage usage) {
        if (guidance != null) return new AiIntentPlan(GENERAL_CHAT, rewrite.question(), false, false, Route.GUIDANCE,
                knowledgeAvailable, toolAvailable, false, false, rewrite.limited(), false, guidance, null);
        boolean fallback = model == null;
        AiIntentTypeEnum type = fallback ? KNOWLEDGE_QUERY : model.intentType();
        boolean knowledge = fallback || model.needKnowledge();
        boolean tool = historyToolDependency || !fallback && model.needTool();
        switch (type) {
            case KNOWLEDGE_QUERY, FOLLOW_UP, SUMMARIZE, COMPARE -> knowledge = true;
            case TOOL_QUERY -> tool = true;
            case COMPREHENSIVE -> { knowledge = true; tool = true; }
            case GENERAL_CHAT -> {
                boolean independent = !contextual && !knowledge && !tool && !rewrite.limited()
                        && original.equals(rewrite.question()) && !CONTEXT_OR_DATA.matcher(original).find();
                if (mode != AiAnswerModeEnum.KNOWLEDGE_ONLY && independent)
                    return new AiIntentPlan(GENERAL_CHAT, rewrite.question(), false, false, Route.GENERAL,
                            knowledgeAvailable, toolAvailable, false, false, false, modelCalled, null, usage);
                knowledge = true; type = KNOWLEDGE_QUERY;
            }
        }
        if (knowledge && tool) type = COMPREHENSIVE;
        // A tool-only question still requires actual tool evidence; no free-answer fallback.
        return new AiIntentPlan(type, rewrite.question(), knowledge, tool, Route.EVIDENCE_REQUIRED,
                knowledgeAvailable, toolAvailable, mode != AiAnswerModeEnum.KNOWLEDGE_ONLY,
                fallback, rewrite.limited(), modelCalled, null, usage);
    }
}
