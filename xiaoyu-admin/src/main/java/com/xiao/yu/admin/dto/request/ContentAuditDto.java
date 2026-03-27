package com.xiao.yu.admin.dto.request;

import lombok.Data;

import java.util.List;

/**
 * 内容审核请求DTO
 */
@Data
public class ContentAuditDto {
    /**
     * 内容ID列表
     */
    private List<Long> ids;

    /**
     * 审核状态（1-通过，2-拒绝）
     */
    private Integer status;
}
