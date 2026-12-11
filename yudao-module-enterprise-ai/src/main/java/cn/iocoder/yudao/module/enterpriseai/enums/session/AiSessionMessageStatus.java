package cn.iocoder.yudao.module.enterpriseai.enums.session;

public interface AiSessionMessageStatus {
    int GENERATING = 0;
    int COMPLETED = 1;
    int FAILED = 2;
    int STOPPED = 3;
    String USER = "USER";
    String ASSISTANT = "ASSISTANT";
}
