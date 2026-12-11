package cn.iocoder.yudao.module.enterpriseai.controller.admin.agent.vo;
import java.util.List;
public record AiAgentToolListRespVO(Long agentId, Long revision, boolean canSave, String saveUnavailableReason,
        List<Binding> bindings, List<Option> options) {
    public record Binding(Long toolId, String code, String name, String description, Integer status, Integer toolStatus, boolean bindable) {}
    public record Option(Long toolId, String code, String name, String description, Integer toolStatus, boolean bindable) {}
}
