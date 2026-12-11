package cn.iocoder.yudao.module.enterpriseai.service.session.runtime;

import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.session.AiSessionMessageDO;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import jakarta.annotation.Resource;
import java.util.List;
import java.util.Map;

/** One bounded hash per accepted request. Redis is a replay cache, never an execution lock. */
@Component
public class AiRoundJournal {
    private static final DefaultRedisScript<Long> APPEND = new DefaultRedisScript<>("""
            local n = tonumber(redis.call('HGET', KEYS[1], 'n') or '0')
            local b = tonumber(redis.call('HGET', KEYS[1], 'bytes') or '0')
            if n ~= tonumber(ARGV[1]) or n >= 2048 or b + string.len(ARGV[2]) > 2097152 then return 0 end
            redis.call('HSET', KEYS[1], tostring(n+1), ARGV[2], 'n', n+1, 'bytes', b+string.len(ARGV[2]))
            redis.call('EXPIRE', KEYS[1], 86400)
            return 1
            """, Long.class);
    @Resource private StringRedisTemplate redis;
    public record Event(String event, tools.jackson.databind.JsonNode data) {
        public static Event of(String event,Object data) {
            return new Event(event,JsonUtils.getObjectMapper().valueToTree(data));
        }
    }
    private String key(AiSessionMessageDO row) {
        return "eai:round:" + row.getTenantId() + ':' + row.getId() + ':' + row.getRequestId();
    }
    public void append(AiSessionMessageDO row, String event, Object data) {
        if (!Boolean.TRUE.equals(row.getJournalValid()) || row.getEventSeq() == null ||
                !Long.valueOf(1).equals(redis.execute(APPEND, List.of(key(row)), row.getEventSeq().toString(),
                        JsonUtils.toJsonString(Event.of(event, data))))) throw new IllegalStateException("Replay unavailable");
    }
    public Event read(AiSessionMessageDO row, int cursor) {
        var result = redis.opsForHash().multiGet(key(row), List.of("n", Integer.toString(cursor+1)));
        int count = result.get(0) == null ? 0 : Integer.parseInt(result.get(0).toString());
        if (count != row.getEventSeq() || result.get(1) == null) throw new IllegalStateException("Replay unavailable");
        var event = JsonUtils.parseObjectQuietly(result.get(1).toString(), Event.class);
        if (event == null || !List.of("stream", "stage", "delta", "refs", "usage", "done", "part").contains(event.event()))
            throw new IllegalStateException("Replay unavailable");
        return event;
    }
    public void verify(AiSessionMessageDO row) {
        Object count = redis.opsForHash().get(key(row), "n");
        if (!Boolean.TRUE.equals(row.getJournalValid()) || (count == null ? 0 : Integer.parseInt(count.toString())) != row.getEventSeq()
                || redis.opsForHash().size(key(row)) != (row.getEventSeq() == 0 ? 0 : row.getEventSeq() + 2L))
            throw new IllegalStateException("Replay unavailable");
    }
}
