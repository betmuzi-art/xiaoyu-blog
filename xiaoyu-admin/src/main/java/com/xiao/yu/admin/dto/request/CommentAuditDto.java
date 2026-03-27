package com.xiao.yu.admin.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 评论审核请求DTO
 */
@Data
public class CommentAuditDto {
    /**
     * 评论ID列表
     */
    @NotEmpty(message = "评论ID列表不能为空")
    private List<Long> ids;

    /**
     * 审核状态（1-通过，2-拒绝）
     */
    @NotNull(message = "审核状态不能为空")
    private Integer status;
}
