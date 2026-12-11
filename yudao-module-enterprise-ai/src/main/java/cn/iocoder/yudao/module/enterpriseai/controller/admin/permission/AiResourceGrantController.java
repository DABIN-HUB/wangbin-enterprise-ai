package cn.iocoder.yudao.module.enterpriseai.controller.admin.permission;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.permission.vo.*;
import cn.iocoder.yudao.module.enterpriseai.enums.permission.AiResourceTypeEnum;
import cn.iocoder.yudao.module.enterpriseai.enums.permission.AiSubjectTypeEnum;
import cn.iocoder.yudao.module.enterpriseai.service.permission.AiAccessPolicyService;
import cn.iocoder.yudao.module.enterpriseai.service.permission.AiResourceGrantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.RESOURCE_ACCESS_DENIED;

@Tag(name = "管理后台 - 企业 AI 资源授权")
@RestController("enterpriseAiResourceGrantController")
@RequestMapping("/enterprise-ai/resource-grant")
@Validated
public class AiResourceGrantController {
    // Coarse HTTP gate; T03 additionally verifies the exact resource-type permission, GRANT and scope.
    private static final String GRANT_PERMISSION = "@ss.hasAnyPermissions('enterprise-ai:agent:grant','enterprise-ai:knowledge:grant','enterprise-ai:tool:grant')";
    @Resource private AiAccessPolicyService accessPolicyService;
    @Resource private AiResourceGrantService resourceGrantService;

    @GetMapping("/resource-page")
    @Operation(summary = "可授权资源分页")
    @PreAuthorize(GRANT_PERMISSION)
    public CommonResult<PageResult<AiGrantableResourceRespVO>> resourcePage(@Valid AiGrantableResourcePageReqVO reqVO) {
        PageResult<AiResourceGrantService.GrantableResource> page = resourceGrantService.resourcePage(accessPolicyService.context(),
                deliveredType(reqVO.getResourceType()), reqVO, reqVO.getName(), reqVO.getStatus(), reqVO.getResourceId());
        return success(new PageResult<>(page.getList().stream().map(row -> new AiGrantableResourceRespVO(row.id(),
                row.name(), row.status(), row.ownerDeptId(), row.ownerDeptName(), row.grantableActions(), row.canSave())).toList(), page.getTotal()));
    }

    @GetMapping("/page")
    @Operation(summary = "资源授权分页")
    @PreAuthorize(GRANT_PERMISSION)
    public CommonResult<PageResult<AiResourceGrantRespVO>> page(@Valid AiResourceGrantPageReqVO reqVO) {
        AiResourceGrantService.GrantFilter filter = new AiResourceGrantService.GrantFilter(
                reqVO.getSubjectType() == null ? null : AiSubjectTypeEnum.valueOf(reqVO.getSubjectType()),
                reqVO.getSubjectId(), reqVO.getAction(), reqVO.getStatus());
        PageResult<AiResourceGrantService.GrantDetail> page = resourceGrantService.pageDetails(accessPolicyService.context(),
                deliveredType(reqVO.getResourceType()), reqVO.getResourceId(), reqVO, filter);
        return success(new PageResult<>(page.getList().stream().map(detail -> {
            AiResourceGrantService.GrantRecord row = detail.grant();
            return new AiResourceGrantRespVO(row.id(), row.subjectType(), row.subjectId(), detail.subjectName(),
                    row.includeChildren(), row.action(), row.expireTime(), row.status(), row.grantorId(), detail.expired(), detail.canModify());
        }).toList(), page.getTotal()));
    }

    @PostMapping("/save")
    @Operation(summary = "新增、更新或恢复资源授权")
    @PreAuthorize(GRANT_PERMISSION)
    public CommonResult<Boolean> save(@Valid @RequestBody AiResourceGrantSaveReqVO reqVO) {
        List<AiResourceGrantService.GrantItem> grants = reqVO.getGrants().stream().map(item ->
                new AiResourceGrantService.GrantItem(AiSubjectTypeEnum.valueOf(item.getSubjectType()), item.getSubjectId(),
                        item.getIncludeChildren(), item.getAction(), item.getExpireTime())).toList();
        resourceGrantService.save(accessPolicyService.context(), deliveredType(reqVO.getResourceType()), reqVO.getResourceId(), grants);
        return success(true);
    }

    @PutMapping("/revoke")
    @Operation(summary = "批量撤销资源授权")
    @PreAuthorize(GRANT_PERMISSION)
    public CommonResult<Boolean> revoke(@Valid @RequestBody AiResourceGrantRevokeReqVO reqVO) {
        resourceGrantService.revoke(accessPolicyService.context(), deliveredType(reqVO.getResourceType()),
                reqVO.getResourceId(), reqVO.getGrantIds());
        return success(true);
    }

    private AiResourceTypeEnum deliveredType(String type) {
        if ("AGENT".equals(type)) return AiResourceTypeEnum.AGENT;
        if ("KNOWLEDGE".equals(type)) return AiResourceTypeEnum.KNOWLEDGE;
        if ("TOOL".equals(type)) return AiResourceTypeEnum.TOOL;
        throw exception(RESOURCE_ACCESS_DENIED);
    }
}
