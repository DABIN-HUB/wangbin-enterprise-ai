package cn.iocoder.yudao.module.enterpriseai.tool.registry;

import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.DependencyRef;
import java.util.Map;

/** Explicitly reviewed enterprise information reads only. No dynamic execution or write operations.
 * Implementations must enforce business permissions before any read and cooperate with cancellation.
 */
public interface AiRegisteredTool {
    String code();
    String description();
    String inputSchema();
    String requiredPermission();
    int defaultTimeoutMs();
    int maxTimeoutMs();
    /** Current business scope eligibility, without reading unapproved business data. */
    boolean canUse(AiToolExecutionContext context);
    /** Validate the requested resource scope and domain values before executing a read. */
    boolean canRead(AiToolExecutionContext context, Map<String, Object> arguments);
    AiToolResult execute(AiToolExecutionContext context, Map<String, Object> arguments);
    /** Verify each concrete resource reference against current business permissions. */
    boolean canReadDependency(AiToolExecutionContext context, DependencyRef dependency);
    /** Verify all returned business data, including summary, is supported by the supplied references and safe to disclose. */
    boolean verifyResult(AiToolExecutionContext context, Map<String, Object> arguments, AiToolResult result);
}
