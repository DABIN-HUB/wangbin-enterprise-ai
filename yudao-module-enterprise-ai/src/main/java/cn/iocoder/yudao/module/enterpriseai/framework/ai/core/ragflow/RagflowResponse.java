package cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow;

import java.util.List;
public record RagflowResponse<T>(List<T> rows, long total) {
    public RagflowResponse { rows = List.copyOf(rows); }
}
