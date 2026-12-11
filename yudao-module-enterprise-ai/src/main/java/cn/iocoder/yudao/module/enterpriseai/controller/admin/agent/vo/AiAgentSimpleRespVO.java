package cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo;

import java.util.Set;

/** Management-only directory; no system prompt, model binding or employee-use projection. */
public record AiAgentSimpleRespVO(Long id, String name, String avatar, Integer status, Set<String> capabilities) {}
