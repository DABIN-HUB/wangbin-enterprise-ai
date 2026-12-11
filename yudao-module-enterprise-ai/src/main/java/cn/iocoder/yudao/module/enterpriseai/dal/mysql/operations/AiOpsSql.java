package cn.iocoder.yudao.module.enterpriseai.dal.mysql.operations;
/** All reads share the same explicit tenant, scope and filter predicates. */
public final class AiOpsSql {
    private AiOpsSql() {}
    public static final String LOG_FROM = " FROM eai_request_log r WHERE r.tenant_id = #{q.tenantId} AND r.deleted = 0 ";
    // Compile-time constants are required by @Select. Keep the scope structure identical across projections.
    public static final String LOG_SCOPE = """
        <if test="!q.all">
          AND (1 = 0
            <if test="q.self"> OR r.user_id = #{q.actorId} </if>
            <if test="!q.deptIds.isEmpty()"> OR r.owner_dept_id IN
              <foreach collection="q.deptIds" item="dept" open="(" separator="," close=")">#{dept}</foreach>
            </if>)
        </if>
        <if test="q.userId != null"> AND r.user_id = #{q.userId} </if>
        <if test="q.ownerDeptId != null"> AND r.owner_dept_id = #{q.ownerDeptId} </if>
        """;
    public static final String LOG_FILTER = LOG_FROM + LOG_SCOPE + """
        <if test="q.start != null"> AND r.begin_time &gt;= #{q.start} AND r.begin_time &lt; #{q.end} </if>
        <if test="q.agentId != null"> AND r.agent_id = #{q.agentId} </if>
        <if test="q.modelId != null"> AND r.model_id = #{q.modelId} </if>
        <if test="q.status != null"> AND r.status = #{q.status} </if>
        <if test="q.requestId != null"> AND r.request_id = #{q.requestId} </if>
        <if test="q.sessionId != null"> AND r.session_id = #{q.sessionId} </if>
        """;
    public static final String SESSION_SCOPE = """
        <if test="!q.all">
          AND (1 = 0
            <if test="q.self"> OR s.user_id = #{q.actorId} </if>
            <if test="!q.deptIds.isEmpty()"> OR u.dept_id IN
              <foreach collection="q.deptIds" item="dept" open="(" separator="," close=")">#{dept}</foreach>
            </if>)
        </if>
        <if test="q.userId != null"> AND s.user_id = #{q.userId} </if>
        <if test="q.ownerDeptId != null"> AND u.dept_id = #{q.ownerDeptId} </if>
        <if test="q.agentId != null"> AND s.agent_id = #{q.agentId} </if>
        """;
    public static final String USER_JOIN = " LEFT JOIN system_users u ON u.tenant_id = s.tenant_id AND u.id = s.user_id AND u.deleted = 0 ";
    public static final String SESSION_FILTER = " FROM eai_session s " + USER_JOIN + " WHERE s.tenant_id = #{q.tenantId} AND s.deleted = 0 "
        + SESSION_SCOPE + """
        <if test="q.start != null"> AND s.update_time &gt;= #{q.start} AND s.update_time &lt; #{q.end} </if>
        <if test="q.modelId != null"> AND s.model_id = #{q.modelId} </if>
        """;
    public static final String MESSAGE_FILTER = " FROM eai_session_message m JOIN eai_session s ON s.tenant_id = m.tenant_id AND s.id = m.session_id AND s.deleted = 0 "
        + USER_JOIN + " WHERE m.tenant_id = #{q.tenantId} AND m.deleted = 0 AND s.id = #{id} " + SESSION_SCOPE;
    // A logically deleted session retains valid feedback history, but can never authorize its comment.
    public static final String FEEDBACK_FILTER = " " + """
        FROM eai_session_message_feedback f
        JOIN eai_session_message m ON m.tenant_id = f.tenant_id AND m.id = f.message_id AND m.deleted = 0 AND m.role = 'ASSISTANT' AND m.status = 1
        JOIN eai_session s ON s.tenant_id = m.tenant_id AND s.id = m.session_id AND s.user_id = f.user_id
        """ + USER_JOIN + """
        WHERE f.tenant_id = #{q.tenantId} AND f.deleted = 0 AND f.status = 0 AND f.feedback_type IN ('LIKE','DISLIKE')
        """ + SESSION_SCOPE + """
        <if test="q.start != null"> AND f.update_time &gt;= #{q.start} AND f.update_time &lt; #{q.end} </if>
        <if test="q.modelId != null"> AND m.model_id = #{q.modelId} </if>
        <if test="q.type != null"> AND f.feedback_type = #{q.type} </if>
        """;
    public static final String LIMIT = " LIMIT #{q.limit} OFFSET #{q.offset} ";
}
