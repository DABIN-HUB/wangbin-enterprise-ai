package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.apilog.core.annotation.ApiAccessLog;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.chunk.AiKnowledgeChunkVO.*;
import cn.iocoder.yudao.module.enterpriseai.service.knowledge.AiKnowledgeChunkServiceImpl;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name="管理后台 - 企业 AI 知识库分段")
@RestController("enterpriseAiKnowledgeChunkController")
@RequestMapping("/enterprise-ai/knowledge/chunk")
@Validated
@ApiAccessLog(requestEnable=false,responseEnable=false,sanitizeKeys={"content","keywords"})
public class AiKnowledgeChunkController {
    @Resource private AiKnowledgeChunkServiceImpl service;
    @Resource private cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RagflowKnowledgeRetrievalService retrieval;

    @GetMapping("/retrieval-simple-list") @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge:retrieve')")
    public CommonResult<List<cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.chunk.RetrievalSearchRespVO.DirectoryItem>> retrievalSimpleList() {
        return success(retrieval.directory(null));
    }
    @PostMapping("/search") @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge:retrieve')")
    public CommonResult<cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.chunk.RetrievalSearchRespVO> search(
            @Valid @RequestBody cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.chunk.RetrievalSearchReqVO req) {
        return success(retrieval.search(req.knowledgeId(),req.query(),req.topK()));
    }
    // Validation/deserialization exceptions may include rejected plaintext; return a fixed local message.
    @ExceptionHandler({org.springframework.web.bind.MethodArgumentNotValidException.class,
            org.springframework.http.converter.HttpMessageNotReadableException.class,
            jakarta.validation.ConstraintViolationException.class})
    public CommonResult<?> invalidPayload() {
        return CommonResult.error(cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.DOCUMENT_CONFIG_INVALID);
    }
    @GetMapping("/knowledge-simple-list") @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-chunk:query')")
    public CommonResult<List<Knowledge>> knowledgeSimpleList() { return success(service.knowledgeSimpleList()); }
    @GetMapping("/document-page") @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-chunk:query')")
    public CommonResult<PageResult<Document>> documentPage(@Valid DocumentPage req) { return success(service.documentPage(req)); }
    @GetMapping("/page") @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-chunk:query')")
    public CommonResult<PageResult<Row>> page(@Valid ChunkPage req) { return success(service.page(req)); }
    @GetMapping("/get") @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-chunk:query')")
    public CommonResult<Row> get(@RequestParam("documentId") @Positive Long id,@RequestParam("chunkId") @Pattern(regexp="[A-Za-z0-9_-]{1,128}") String chunkId) { return success(service.get(id,chunkId)); }
    @PostMapping("/create") @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-chunk:create')")
    public CommonResult<Mutation> create(@Valid @RequestBody Create req) { return success(service.create(req)); }
    @PutMapping("/update") @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-chunk:update')")
    public CommonResult<Mutation> update(@Valid @RequestBody Update req) { return success(service.update(req)); }
    @PutMapping("/update-status") @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-chunk:enable')")
    public CommonResult<Mutation> status(@Valid @RequestBody Status req) { return success(service.status(req)); }
    @DeleteMapping("/delete") @PreAuthorize("@ss.hasPermission('enterprise-ai:knowledge-chunk:delete')")
    public CommonResult<Mutation> delete(@RequestParam("documentId") @Positive Long id,@RequestParam("chunkId") @Pattern(regexp="[A-Za-z0-9_-]{1,128}") String chunkId,@RequestParam("revision") @PositiveOrZero Long revision) { return success(service.delete(id,chunkId,revision)); }
}
