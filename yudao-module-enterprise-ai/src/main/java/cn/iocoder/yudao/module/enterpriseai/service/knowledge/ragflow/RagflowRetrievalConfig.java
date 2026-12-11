package cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow;

import java.math.BigDecimal;
import java.util.function.Function;

/**
 * 知识库基础检索配置及助手、绑定层的非空覆盖项。
 * null 表示不覆盖；合并后由业务服务校验完整配置、远端版本能力及系统硬预算。
 */
public record RagflowRetrievalConfig(Integer topK, BigDecimal similarityThreshold, BigDecimal keywordWeight,
                                     Integer candidateCount, String rerankModel, Integer maxEvidenceChars) {

    public static final int TOP_K_MIN = 1, TOP_K_MAX = 100, CANDIDATE_MAX = 4096,
            MAX_EVIDENCE_CHARS = 32768, RERANK_MODEL_MAX_LENGTH = 255;

    public boolean complete() {
        return topK != null && similarityThreshold != null && keywordWeight != null
                && candidateCount != null && maxEvidenceChars != null;
    }

    /** Validate the final overlay, not an intermediate value superseded by a binding. */
    public static RagflowRetrievalConfig merge(RagflowRetrievalConfig base, RagflowRetrievalConfig agent,
                                                RagflowRetrievalConfig binding) {
        return new RagflowRetrievalConfig(effectiveValue(RagflowRetrievalConfig::topK, base, agent, binding),
                effectiveValue(RagflowRetrievalConfig::similarityThreshold, base, agent, binding),
                effectiveValue(RagflowRetrievalConfig::keywordWeight, base, agent, binding),
                effectiveValue(RagflowRetrievalConfig::candidateCount, base, agent, binding),
                effectiveValue(RagflowRetrievalConfig::rerankModel, base, agent, binding),
                effectiveValue(RagflowRetrievalConfig::maxEvidenceChars, base, agent, binding));
    }

    private static <T> T effectiveValue(Function<RagflowRetrievalConfig, T> getter,
                                        RagflowRetrievalConfig base, RagflowRetrievalConfig agent, RagflowRetrievalConfig binding) {
        T value = binding == null ? null : getter.apply(binding);
        if (value != null) return value;
        value = agent == null ? null : getter.apply(agent);
        return value != null ? value : base == null ? null : getter.apply(base);
    }

    public RagflowRetrievalConfig {
        if (topK != null && (topK < TOP_K_MIN || topK > TOP_K_MAX)) {
            throw new IllegalArgumentException("topK 必须在 1 到 100 之间");
        }
        if (similarityThreshold != null && (similarityThreshold.signum() < 0
                || similarityThreshold.compareTo(BigDecimal.ONE) > 0)) {
            throw new IllegalArgumentException("similarityThreshold 必须在 0 到 1 之间");
        }
        if (keywordWeight != null && (keywordWeight.signum() < 0 || keywordWeight.compareTo(BigDecimal.ONE) > 0)) {
            throw new IllegalArgumentException("keywordWeight 必须在 0 到 1 之间");
        }
        if (candidateCount != null && (candidateCount < 1 || candidateCount > CANDIDATE_MAX || (topK != null && candidateCount < topK))) {
            throw new IllegalArgumentException("candidateCount 必须在 1 到 4096 之间且不少于 topK");
        }
        if (rerankModel != null && (rerankModel.codePoints().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c))
                || rerankModel.length() > RERANK_MODEL_MAX_LENGTH
                || !rerankModel.equals(rerankModel.strip()) || rerankModel.codePoints().anyMatch(Character::isISOControl))) {
            throw new IllegalArgumentException("rerankModel 必须为非空且不含控制字符的已配置标识，长度不超过 255");
        }
        if (maxEvidenceChars != null && (maxEvidenceChars < 1 || maxEvidenceChars > MAX_EVIDENCE_CHARS)) {
            throw new IllegalArgumentException("maxEvidenceChars 必须在 1 到 32768 之间");
        }
    }

}
