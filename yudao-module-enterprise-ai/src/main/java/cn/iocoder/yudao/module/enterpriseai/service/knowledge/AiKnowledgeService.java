package cn.iocoder.yudao.module.enterpriseai.service.knowledge;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.knowledge.*;
import jakarta.validation.Valid;
import java.util.List;

public interface AiKnowledgeService {
    Long create(@Valid AiKnowledgeSaveReqVO request);
    void update(@Valid AiKnowledgeSaveReqVO request);
    void updateStatus(@Valid AiKnowledgeStatusReqVO request);
    void delete(Long id, Long revision);
    AiKnowledgeAgentsRespVO agents(Long knowledgeId);
    AiKnowledgeStatisticsRespVO statistics(Long knowledgeId);
    void updateSearchConfig(@Valid AiKnowledgeSearchConfigReqVO request);
    AiKnowledgeParserOptionsRespVO parserOptions();
    PageResult<AiKnowledgeRespVO> page(@Valid AiKnowledgePageReqVO request, boolean mine);
    AiKnowledgeRespVO get(Long id);
    List<AiKnowledgeSimpleRespVO> simpleList();
    List<AiKnowledgeDocumentAccessRespVO> documentSimpleList();
    AiKnowledgeCreateOptionsRespVO createOptions();
}
