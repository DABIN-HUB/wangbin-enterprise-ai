package cn.iocoder.yudao.module.enterpriseai.controller.admin.session.vo.message;

import com.fasterxml.jackson.annotation.JsonInclude;
import cn.iocoder.yudao.module.enterpriseai.service.session.evidence.AiEvidence;
import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SourceVO(int refNo, AiEvidence.SourceType sourceType, Long knowledgeId, Long documentId,
                       Integer documentVersion, String title, String excerpt, BigDecimal score,
                       Location location, boolean canReadSource, boolean canDownload, VersionStatus versionStatus) {
    public record Location(int page) {}
    public enum VersionStatus { CURRENT, HISTORICAL, NOT_APPLICABLE }
}
