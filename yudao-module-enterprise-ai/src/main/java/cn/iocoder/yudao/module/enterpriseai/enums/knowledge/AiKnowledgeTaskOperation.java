package cn.iocoder.yudao.module.enterpriseai.enums.knowledge;

import cn.iocoder.yudao.module.enterpriseai.enums.permission.AiKnowledgeActionEnum;

import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.*;

/** Each operation has its own function permission; document actions do not inherit MANAGE. */
public enum AiKnowledgeTaskOperation {
    CREATE_DATASET(KNOWLEDGE_CREATE, false, false),
    UPDATE_DATASET(KNOWLEDGE_UPDATE, false, false),
    DELETE_DATASET(KNOWLEDGE_DELETE, false, false),
    UPLOAD_DOCUMENT(KNOWLEDGE_DOCUMENT_UPLOAD, true, true),
    REPLACE_DOCUMENT(KNOWLEDGE_DOCUMENT_UPDATE, true, true),
    CLEANUP_REPLACED_DOCUMENT(KNOWLEDGE_DOCUMENT_UPDATE, true, false),
    UPDATE_DOCUMENT(KNOWLEDGE_DOCUMENT_UPDATE, true, false),
    DELETE_DOCUMENT(KNOWLEDGE_DOCUMENT_DELETE, true, false),
    START_PARSE(KNOWLEDGE_DOCUMENT_PARSE, true, false),
    STOP_PARSE(KNOWLEDGE_DOCUMENT_PARSE, true, false),
    REPARSE_DOCUMENT(KNOWLEDGE_DOCUMENT_PARSE, true, false),
    CREATE_CHUNK(KNOWLEDGE_CHUNK_CREATE, true, false),
    UPDATE_CHUNK(KNOWLEDGE_CHUNK_UPDATE, true, false),
    DELETE_CHUNK(KNOWLEDGE_CHUNK_DELETE, true, false),
    UPDATE_CHUNK_STATUS(KNOWLEDGE_CHUNK_ENABLE, true, false);

    private final String permission;
    private final boolean document;
    private final boolean file;

    AiKnowledgeTaskOperation(String permission, boolean document, boolean file) {
        this.permission = permission;
        this.document = document;
        this.file = file;
    }
    public String permission() { return permission; }
    public boolean document() { return document; }
    public boolean file() { return file; }
    public AiKnowledgeActionEnum action() {
        return document ? AiKnowledgeActionEnum.DOC_MANAGE : AiKnowledgeActionEnum.MANAGE;
    }
    public boolean chunk() { return this == CREATE_CHUNK || this == UPDATE_CHUNK || this == DELETE_CHUNK || this == UPDATE_CHUNK_STATUS; }
    public boolean chunkContent() { return this == CREATE_CHUNK || this == UPDATE_CHUNK; }
    public boolean parse() { return this == START_PARSE || this == STOP_PARSE || this == REPARSE_DOCUMENT; }
}
