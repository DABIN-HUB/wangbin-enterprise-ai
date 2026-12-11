package cn.iocoder.yudao.module.enterpriseai.dal.mysql.usage;

import cn.iocoder.yudao.module.enterpriseai.controller.admin.operations.vo.*;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.operations.AiOpsQuery;
import org.apache.ibatis.annotations.*;
import org.springframework.stereotype.Component;
import java.util.List;
import static cn.iocoder.yudao.module.enterpriseai.dal.mysql.operations.AiOpsSql.*;

/** Aggregate exclusively from the actual accepted-request log; no message or delta join. */
@Mapper
@Component("enterpriseAiUsageMapper")
public interface AiUsageMapper {
    String METRICS = """
        COUNT(*) request_count, CAST(COALESCE(SUM(r.model_call_count),0) AS CHAR) model_call_count,
        COUNT(CASE WHEN r.status = 10 THEN 1 END) running_count,
        COUNT(CASE WHEN r.status = 20 THEN 1 END) success_count,
        COUNT(CASE WHEN r.status = 30 THEN 1 END) failure_count,
        COUNT(CASE WHEN r.status = 40 THEN 1 END) cancel_count,
        CAST(SUM(CASE WHEN r.input_tokens &gt;= 0 THEN r.input_tokens END) AS CHAR) input_tokens,
        CAST(SUM(CASE WHEN r.output_tokens &gt;= 0 THEN r.output_tokens END) AS CHAR) output_tokens,
        CAST(SUM(CASE WHEN r.total_tokens &gt;= 0 THEN r.total_tokens END) AS CHAR) total_tokens,
        COUNT(CASE WHEN r.input_tokens &gt;= 0 THEN 1 END) input_known_requests,
        COUNT(CASE WHEN r.output_tokens &gt;= 0 THEN 1 END) output_known_requests,
        COUNT(CASE WHEN r.total_tokens &gt;= 0 THEN 1 END) total_known_requests,
        COUNT(CASE WHEN r.model_call_count &gt; 0 THEN 1 END) usage_request_count
        """;
    String GROUP = " GROUP BY r.provider_id, r.model_id, r.model, r.platform ";
    @Select("<script>SELECT " + METRICS + LOG_FILTER + "</script>")
    AiUsageSummaryVO summary(@Param("q") AiOpsQuery q);
    @Select("<script>SELECT DATE(r.begin_time) date, " + METRICS + LOG_FILTER + " GROUP BY DATE(r.begin_time) ORDER BY DATE(r.begin_time)</script>")
    List<AiUsageTrendVO> trend(@Param("q") AiOpsQuery q);
    @Select("<script>SELECT COUNT(*) FROM (SELECT r.provider_id, r.model_id, r.model, r.platform" + LOG_FILTER + GROUP + ") groups_count</script>")
    long groupCount(@Param("q") AiOpsQuery q);
    @Select("<script>SELECT r.provider_id, r.model_id, r.model, r.platform, " + METRICS + LOG_FILTER + GROUP
            + " ORDER BY request_count DESC, r.model_id, r.provider_id, r.model, r.platform " + LIMIT + "</script>")
    List<AiUsageModelVO> page(@Param("q") AiOpsQuery q);
}
