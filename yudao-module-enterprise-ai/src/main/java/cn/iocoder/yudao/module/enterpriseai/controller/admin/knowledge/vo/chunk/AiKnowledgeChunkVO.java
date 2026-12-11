package cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.chunk;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.module.enterpriseai.enums.knowledge.AiKnowledgeTaskStatus;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.util.List;
import java.util.Set;

public final class AiKnowledgeChunkVO {
    private AiKnowledgeChunkVO() {}
    public record Knowledge(Long id,String name,Integer status,String syncStatus,Set<String> capabilities) {}
    public record Document(Long id,Long knowledgeId,String name,Integer version,Long revision,Integer status,String syncStatus,String parseStatus,Integer chunkCount,
                           boolean canRead,boolean canCreate,boolean canUpdate,boolean canDelete,boolean canEnable,boolean canViewTasks) {}
    public record Row(Long documentId,String chunkId,String content,List<String> keywords,Boolean available,Integer version,Long revision) {}
    public record Mutation(Long documentId,Long taskId,AiKnowledgeTaskStatus status,String error) {}
    public record Create(@NotNull @Positive Long documentId,@NotBlank @Size(max=65536) String content,@Size(max=100) List<@NotBlank @Size(max=255) String> keywords,@NotNull @PositiveOrZero Long revision) {}
    public record Update(@NotNull @Positive Long documentId,@NotBlank @Pattern(regexp="[A-Za-z0-9_-]{1,128}") String chunkId,@NotBlank @Size(max=65536) String content,@Size(max=100) List<@NotBlank @Size(max=255) String> keywords,@NotNull @PositiveOrZero Long revision) {}
    public record Status(@NotNull @Positive Long documentId,@NotEmpty @Size(max=20) List<@NotBlank @Pattern(regexp="[A-Za-z0-9_-]{1,128}") String> chunkIds,@NotNull Boolean available,@NotNull @PositiveOrZero Long revision) {}
    @Data @EqualsAndHashCode(callSuper=true)
    public static class DocumentPage extends PageParam {
        @NotNull @Positive private Long knowledgeId;
        @Size(max=255) private String name;
    }
    @Data @EqualsAndHashCode(callSuper=true)
    public static class ChunkPage extends PageParam {
        @NotNull @Positive private Long documentId;
    }
}
