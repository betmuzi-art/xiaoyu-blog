package com.xiao.yu.message.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CommentDto {
    @NotNull(message = "留言ID不能为空")
    private Long messageId;

    @NotBlank(message = "评论内容不能为空")
    private String content;

    private Long quoteCommentId;
}
