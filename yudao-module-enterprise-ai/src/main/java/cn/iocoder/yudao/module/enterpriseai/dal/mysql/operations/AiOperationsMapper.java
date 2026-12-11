package cn.iocoder.yudao.module.enterpriseai.dal.mysql.operations;

import cn.iocoder.yudao.module.enterpriseai.controller.admin.operations.vo.*;
import org.apache.ibatis.annotations.*;
import java.util.List;
import static cn.iocoder.yudao.module.enterpriseai.dal.mysql.operations.AiOpsSql.*;

/** Explicit projection queries; never select private conversation content. */
@Mapper
public interface AiOperationsMapper {
    String LOG_COLUMNS = "r.id, r.request_id, r.user_id, r.owner_dept_id, r.agent_id, r.session_id, r.provider_id, r.model_id, r.model, r.platform, r.status, r.begin_time, r.end_time, "
            + "CASE WHEN r.duration &gt;= 0 THEN r.duration END duration, r.model_call_count, "
            + "CASE WHEN r.input_tokens &gt;= 0 THEN r.input_tokens END input_tokens, CASE WHEN r.output_tokens &gt;= 0 THEN r.output_tokens END output_tokens, "
            + "CASE WHEN r.total_tokens &gt;= 0 THEN r.total_tokens END total_tokens, CASE WHEN r.cache_read_input_tokens &gt;= 0 THEN r.cache_read_input_tokens END cache_read_input_tokens, "
            + "CASE WHEN r.error_code IS NULL THEN NULL ELSE CASE r.error_code "
            + "WHEN 'USER_STOPPED' THEN 'USER_STOPPED' WHEN 'SESSION_DELETED' THEN 'SESSION_DELETED' "
            + "WHEN 'ROUND_EXPIRED' THEN 'ROUND_EXPIRED' WHEN 'ROUND_RESTRICTED' THEN 'ROUND_RESTRICTED' "
            + "WHEN 'MODEL_CALL_FAILED' THEN 'MODEL_CALL_FAILED' WHEN 'WORKER_BUSY' THEN 'WORKER_BUSY' "
            + "WHEN 'CLAIM_UNAVAILABLE' THEN 'CLAIM_UNAVAILABLE' ELSE 'ROUND_FAILED' END END error_code";
    @Select("<script>SELECT COUNT(*)" + LOG_FILTER + "</script>")
    long logCount(@Param("q") AiOpsQuery q);
    @Select("<script>SELECT " + LOG_COLUMNS + LOG_FILTER + " ORDER BY r.begin_time DESC, r.id DESC " + LIMIT + "</script>")
    List<AiRequestLogRespVO> logs(@Param("q") AiOpsQuery q);
    @Select("<script>SELECT " + LOG_COLUMNS + LOG_FILTER + " AND r.id = #{id}</script>")
    AiRequestLogRespVO log(@Param("q") AiOpsQuery q, @Param("id") Long id);
    @Select("<script>SELECT CASE WHEN CHAR_LENGTH(CAST(r.stage_summary AS CHAR)) &lt;= 8192 THEN CAST(r.stage_summary AS CHAR) END" + LOG_FILTER + " AND r.id = #{id}</script>")
    String stages(@Param("q") AiOpsQuery q, @Param("id") Long id);

    String SESSION_COLUMNS = "s.id, s.agent_id, s.user_id, u.dept_id owner_dept_id, s.model_id, s.create_time, s.update_time";
    @Select("<script>SELECT COUNT(*)" + SESSION_FILTER + "</script>")
    long sessionCount(@Param("q") AiOpsQuery q);
    @Select("<script>SELECT " + SESSION_COLUMNS + SESSION_FILTER + " ORDER BY s.update_time DESC, s.id DESC " + LIMIT + "</script>")
    List<AiSessionOpsRespVO> sessions(@Param("q") AiOpsQuery q);
    @Select("<script>SELECT " + SESSION_COLUMNS + SESSION_FILTER + " AND s.id = #{id}</script>")
    AiSessionOpsRespVO session(@Param("q") AiOpsQuery q, @Param("id") Long id);
    @Select("<script>SELECT COUNT(*)" + MESSAGE_FILTER + "</script>")
    long messageCount(@Param("q") AiOpsQuery q, @Param("id") Long id);
    @Select("<script>SELECT m.id, m.session_id, m.role, m.status, m.parent_message_id, m.attempt_no, m.active_answer, m.model_id, m.create_time " + MESSAGE_FILTER + " ORDER BY m.id DESC " + LIMIT + "</script>")
    List<AiSessionMessageOpsRespVO> messages(@Param("q") AiOpsQuery q, @Param("id") Long id);

    String FEEDBACK_COLUMNS = "f.id, f.message_id, m.session_id, f.user_id, u.dept_id owner_dept_id, s.agent_id, f.feedback_type, f.create_time, f.update_time";
    @Select("<script>SELECT COUNT(*)" + FEEDBACK_FILTER + "</script>")
    long feedbackCount(@Param("q") AiOpsQuery q);
    @Select("<script>SELECT " + FEEDBACK_COLUMNS + FEEDBACK_FILTER + " ORDER BY f.update_time DESC, f.id DESC " + LIMIT + "</script>")
    List<AiFeedbackOpsRespVO> feedback(@Param("q") AiOpsQuery q);
    @Select("<script>SELECT " + FEEDBACK_COLUMNS + FEEDBACK_FILTER + " AND f.id = #{id}</script>")
    AiFeedbackOpsRespVO feedbackRow(@Param("q") AiOpsQuery q, @Param("id") Long id);
    @Select("<script>SELECT f.comment" + FEEDBACK_FILTER + " AND s.deleted = 0 AND f.id = #{id}</script>")
    String comment(@Param("q") AiOpsQuery q, @Param("id") Long id);
    @Select("<script>SELECT COUNT(*) feedback_count, COUNT(CASE WHEN f.feedback_type = 'LIKE' THEN 1 END) like_count, COUNT(CASE WHEN f.feedback_type = 'DISLIKE' THEN 1 END) dislike_count" + FEEDBACK_FILTER + "</script>")
    AiFeedbackStatisticsVO feedbackStats(@Param("q") AiOpsQuery q);
}
