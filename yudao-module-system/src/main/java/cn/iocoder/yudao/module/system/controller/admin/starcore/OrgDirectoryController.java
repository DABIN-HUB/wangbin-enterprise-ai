package cn.iocoder.yudao.module.system.controller.admin.starcore;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.system.service.starcore.DirectoryIdentity;
import cn.iocoder.yudao.module.system.service.starcore.OrgDirectoryService;
import cn.iocoder.yudao.module.system.service.starcore.OrgDirectoryService.Change;
import cn.iocoder.yudao.module.system.service.starcore.OrgDirectoryService.Kind;
import cn.iocoder.yudao.module.system.service.starcore.OrgDirectoryService.Node;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 星核组织目录")
@RestController
@RequestMapping("/system/starcore/org")
@Validated
@RequiredArgsConstructor
public class OrgDirectoryController {
    private static final String OBJECT_ID = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
    private final OrgDirectoryService directory;
    private final DirectoryIdentity identity;

    public record Subject(String userId, String loginTenantId) {}
    public record Create(@NotNull Kind type, @NotBlank @Size(max = 100) String name) {}
    public record Affiliation(@NotNull @Pattern(regexp = OBJECT_ID) String enterpriseId,
                              @JsonProperty(value = "groupId", required = true) @Pattern(regexp = OBJECT_ID) String groupId,
                              @NotNull @Min(1) Integer version, @NotBlank @Size(max = 300) String reason) {}
    public record Disable(@NotNull @Pattern(regexp = OBJECT_ID) String id, @NotNull @Min(1) Integer version,
                          @NotBlank @Size(max = 300) String reason) {}

    @GetMapping("/subject")
    @PreAuthorize("isAuthenticated()")
    public CommonResult<Subject> subject() {
        var actor = identity.current();
        return success(new Subject(Long.toString(actor.userId()), Long.toString(actor.tenantId())));
    }

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('starcore:org:query')")
    public CommonResult<PageResult<Node>> page(@RequestParam Kind type, @RequestParam(required = false) @Size(max = 100) String name,
            @RequestParam(required = false) @Pattern(regexp = OBJECT_ID) String groupId, @Valid PageParam page) {
        return success(directory.page(type, name, groupId, page));
    }

    @GetMapping("/history")
    @PreAuthorize("@ss.hasPermission('starcore:org:query')")
    public CommonResult<PageResult<Change>> history(@RequestParam @Pattern(regexp = OBJECT_ID) String id, @Valid PageParam page) {
        return success(directory.history(id, page));
    }

    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('starcore:org:create')")
    public CommonResult<String> create(@RequestBody @Valid Create body) {
        return success(directory.create(body.type(), body.name()));
    }

    @PutMapping("/affiliation")
    @PreAuthorize("@ss.hasPermission('starcore:org:update')")
    public CommonResult<Boolean> affiliate(@RequestBody @Valid Affiliation body) {
        directory.affiliate(body.enterpriseId(), body.groupId(), body.version(), body.reason());
        return success(true);
    }

    @PutMapping("/disable")
    @PreAuthorize("@ss.hasPermission('starcore:org:update')")
    public CommonResult<Boolean> disable(@RequestBody @Valid Disable body) {
        directory.disable(body.id(), body.version(), body.reason());
        return success(true);
    }
}
