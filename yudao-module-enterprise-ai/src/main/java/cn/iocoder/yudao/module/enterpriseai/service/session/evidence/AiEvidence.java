package cn.iocoder.yudao.module.enterpriseai.service.session.evidence;

import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Set;

/**
 * 实际收集的内部证据及访问依赖，不直接作为员工来源响应。
 * 来源快照、字符预算及当前资源权限由证据服务核验；未知依赖不得作为有效证据。
 */
public record AiEvidence(SourceType sourceType, int refNo, Long knowledgeId, Long documentId,
                         Integer documentVersion, String remoteChunkId, String toolCode, String title,
                         String excerpt, BigDecimal score, JsonNode location, Set<DependencyRef> dependencies) {

    public AiEvidence {
        Objects.requireNonNull(sourceType, "sourceType");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(excerpt, "excerpt");
        if (refNo < 1) {
            throw new IllegalArgumentException("refNo 必须为正整数");
        }
        dependencies = Set.copyOf(dependencies);
        if (dependencies.isEmpty()) {
            throw new IllegalArgumentException("证据必须包含明确的资源依赖");
        }
        if (sourceType == SourceType.KNOWLEDGE) {
            if (knowledgeId == null || documentId == null || documentVersion == null) {
                throw new IllegalArgumentException("知识证据缺少本地知识库、文档或版本");
            }
            if (!dependencies.contains(new DependencyRef(DependencyRef.Kind.KNOWLEDGE, knowledgeId,
                    documentId, documentVersion, null))) {
                throw new IllegalArgumentException("知识证据缺少对应文档版本的资源依赖");
            }
        } else {
            if (toolCode == null || toolCode.isBlank()) {
                throw new IllegalArgumentException("工具证据缺少工具标识");
            }
            if (dependencies.stream().noneMatch(dependency -> dependency.kind() == DependencyRef.Kind.TOOL
                    && toolCode.equals(dependency.toolCode()))) {
                throw new IllegalArgumentException("工具证据缺少对应工具的资源依赖");
            }
        }
        location = location == null ? null : location.deepCopy();
    }

    @Override
    public JsonNode location() {
        return location == null ? null : location.deepCopy();
    }

    public enum SourceType {
        KNOWLEDGE,
        TOOL
    }

}
