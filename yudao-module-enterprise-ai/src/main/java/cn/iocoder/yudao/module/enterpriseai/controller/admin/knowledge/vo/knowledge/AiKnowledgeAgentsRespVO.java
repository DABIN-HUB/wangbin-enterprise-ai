package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.knowledge;

import java.util.List;

public record AiKnowledgeAgentsRespVO(List<Agent> list, boolean deletionAllowed) {
    public record Agent(Long id, String name, String avatar, Integer status, Integer bindingStatus) {}
}
