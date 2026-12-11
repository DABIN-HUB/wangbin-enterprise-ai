package cn.iocoder.yudao.module.enterpriseai.enums.session;

import cn.iocoder.yudao.framework.common.core.ArrayValuable;

import java.util.Arrays;

/**
 * 助手回答模式，枚举名即持久化及接口值。所有模式均不允许无证据编造企业事实。
 */
public enum AiAnswerModeEnum implements ArrayValuable<String> {

    /** 专业助手默认模式；企业知识回答必须基于有效证据。 */
    KNOWLEDGE_ONLY,
    /** 优先使用知识，允许明确标注的通用补充。 */
    KNOWLEDGE_PREFERRED,
    /** 一般问题可以直接回答，企业知识问题仍须实际检索。 */
    GENERAL;

    public String getValue() {
        return name();
    }

    @Override
    public String[] array() {
        return Arrays.stream(values()).map(AiAnswerModeEnum::getValue).toArray(String[]::new);
    }

}
