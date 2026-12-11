package cn.iocoder.yudao.module.enterpriseai.service.session.evidence;

import java.util.Objects;

/**
 * 内部访问依赖。按值去重，支持合并历史传递依赖；读取时仍须重新核验真实资源及权限。
 * KNOWLEDGE 的 resourceId 为本地知识库 ID；TOOL 的 resourceId 为工具核验策略所引用的真实资源 ID。
 */
public record DependencyRef(Kind kind, Long resourceId, Long documentId, Integer version, String toolCode) {

    public DependencyRef {
        Objects.requireNonNull(kind, "kind");
        if (resourceId == null || resourceId <= 0) {
            throw new IllegalArgumentException("resourceId 必须为有效资源 ID");
        }
        if ((documentId == null) != (version == null)
                || (documentId != null && (documentId <= 0 || version < 1))) {
            throw new IllegalArgumentException("文档依赖必须包含有效文档 ID 及版本");
        }
        if (kind == Kind.KNOWLEDGE && (documentId == null || toolCode != null)
                || kind == Kind.TOOL && (toolCode == null || !toolCode.matches("[a-z][a-z0-9_]{0,63}"))) {
            throw new IllegalArgumentException("工具依赖必须有有效工具标识");
        }
    }

    public enum Kind {
        KNOWLEDGE,
        TOOL
    }

}
