package com.xiao.yu.admin.dto.request;

import lombok.Data;

/**
 * 用户查询请求DTO
 */
@Data
public class UserQueryDto {
    /**
     * 页码
     */
    private Integer page = 1;

    /**
     * 每页大小
     */
    private Integer pageSize = 10;

    /**
     * 搜索关键词
     */
    private String keyword;
}
