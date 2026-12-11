package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.document.*;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.AiKnowledgeDocumentServiceImpl;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 企业 AI 知识库文档")
@RestController("enterpriseAiKnowledgeDocumentController")
@RequestMapping("/enterprise-ai/knowledge/document")
@Validated
public class AiKnowledgeDocumentController {
    @Resource private AiKnowledgeDocumentServiceImpl service;

    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-document:query')")
    public CommonResult<PageResult<AiKnowledgeDocumentRespVO>> page(@Valid AiKnowledgeDocumentPageReqVO request) { return success(service.page(request)); }

    @GetMapping("/get")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-document:query')")
    public CommonResult<AiKnowledgeDocumentRespVO> get(@RequestParam("id") @Positive Long id) { return success(service.get(id)); }

    @GetMapping("/upload-policy")
    @PreAuthorize("@ss.hasAnyPermissions('enterprise-ai:knowledge-document:upload','enterprise-ai:knowledge-document:update')")
    public CommonResult<AiKnowledgeDocumentUploadPolicyRespVO> uploadPolicy(@RequestParam("knowledgeId") @Positive Long knowledgeId) { return success(service.uploadPolicy(knowledgeId)); }

    @PostMapping(value="/upload", consumes="multipart/form-data")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-document:upload')")
    public CommonResult<List<AiKnowledgeDocumentUploadRespVO>> upload(@RequestParam("knowledgeId") @Positive Long knowledgeId,
            @RequestParam("files") List<MultipartFile> files,@RequestParam(value="autoParse",defaultValue="false") boolean autoParse) { return success(service.upload(knowledgeId,files,autoParse)); }

    @PostMapping(value="/replace", consumes="multipart/form-data")
    @PreAuthorize("@ss.hasAnyPermissions('enterprise-ai:knowledge-document:upload','enterprise-ai:knowledge-document:update')")
    public CommonResult<AiKnowledgeDocumentUploadRespVO> replace(@RequestParam("id") @Positive Long id,@RequestParam("file") MultipartFile file,
            @RequestParam("revision") @PositiveOrZero Long revision,@RequestParam(value="autoParse",defaultValue="false") boolean autoParse) { return success(service.replace(id,file,revision,autoParse)); }

    @PostMapping("/parse")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-document:parse')")
    public CommonResult<List<AiKnowledgeDocumentParseRespVO>> parse(@Valid @RequestBody AiKnowledgeDocumentParseReqVO request) {
        return success(service.parse(request.ids()));
    }

    @PostMapping("/cancel-parse")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-document:parse')")
    public CommonResult<List<AiKnowledgeDocumentParseRespVO>> cancelParse(@Valid @RequestBody AiKnowledgeDocumentParseReqVO request) {
        return success(service.cancelParse(request.ids()));
    }

    @PostMapping("/reprocess")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-document:parse')")
    public CommonResult<List<AiKnowledgeDocumentParseRespVO>> reprocess(@Valid @RequestBody AiKnowledgeDocumentParseReqVO request) {
        return success(service.reprocess(request.ids()));
    }

    @GetMapping("/get-process-list")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-document:query')")
    public CommonResult<List<AiKnowledgeDocumentProcessRespVO>> processList(@RequestParam("ids") String ids) {
        return success(service.processList(ids));
    }

    @GetMapping("/preview")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-document:query')")
    public void preview(@RequestParam("id") @Positive Long id,
            @RequestParam(value="expectedVersion",required=false) @PositiveOrZero Integer expectedVersion,
            jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException { service.original(id,true,expectedVersion,response); }
    @GetMapping("/download")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-document:download')")
    public void download(@RequestParam("id") @Positive Long id,
            @RequestParam(value="expectedVersion",required=false) @PositiveOrZero Integer expectedVersion,
            jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException { service.original(id,false,expectedVersion,response); }
    @DeleteMapping("/delete")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-document:delete')")
    public CommonResult<AiKnowledgeDocumentParseRespVO> delete(@RequestParam("id") @Positive Long id,@RequestParam("revision") @PositiveOrZero Long revision) { return success(service.delete(id,revision)); }

    @PutMapping("/update")
    @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-document:update')")
    public CommonResult<Long> update(@Valid @RequestBody AiKnowledgeDocumentUpdateReqVO request) { return success(service.update(request)); }
}
