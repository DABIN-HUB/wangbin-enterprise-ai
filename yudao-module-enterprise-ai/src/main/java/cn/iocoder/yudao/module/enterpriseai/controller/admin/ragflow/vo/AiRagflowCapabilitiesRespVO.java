package cn.iocoder.yudao.module.enterpriseai.controller.admin.ragflow.vo;
import java.util.List;
import static cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowApiVersion.*;

public record AiRagflowCapabilitiesRespVO(String apiVersion, List<String> supportedParsers, Parameters parameters, Features features) {
    public record Parameters(int pageSizeMax, int candidateCountMax, int connectTimeoutMinMs, int connectTimeoutMaxMs,
                             int readTimeoutMinMs, int readTimeoutMaxMs) {}
    public record Features(boolean datasetCrud, boolean documentCrud, boolean documentParsing, boolean documentParserConfig,
                           boolean chunkCrud, boolean chunkAvailability, boolean scopedRetrieval, boolean componentParserConfig,
                           boolean knowledgeCompilation, boolean customPipeline) {}
    public static AiRagflowCapabilitiesRespVO supported() {
        return new AiRagflowCapabilitiesRespVO(VERSION, PARSERS,
                new Parameters(PAGE_MAX, CANDIDATES_MAX, CONNECT_MIN, CONNECT_MAX, READ_MIN, READ_MAX),
                new Features(true, true, true, true, true, true, true, true, false, false));
    }
}
