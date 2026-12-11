package cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow;

import java.util.List;

public final class RagflowApiVersion {
    private RagflowApiVersion() {}
    public static final String VERSION = "v1.1.0";
    public static final List<String> PARSERS = List.of("general", "qa", "manual", "table", "paper", "book", "laws", "presentation", "picture", "one", "audio", "email");
    public static final int PAGE_MAX = 100, CANDIDATES_MAX = 4096;
    public static final int CONNECT_MIN = 1000, CONNECT_MAX = 60000, READ_MIN = 1000, READ_MAX = 300000;
}
