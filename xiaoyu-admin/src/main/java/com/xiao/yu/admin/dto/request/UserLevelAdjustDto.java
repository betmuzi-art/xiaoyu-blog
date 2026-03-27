package com.xiao.yu.admin.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理端用户等级调整请求 DTO
 */
@Data
public class UserLevelAdjustDto {

    /**
     * 目标等级
     */
    @NotNull(message = "目标等级不能为空")
    @Min(value = 1, message = "目标等级必须大于等于 1")
    private Integer targetLevel;

    /**
     * 备注
     */
    @Size(max = 200, message = "备注长度不能超过200")
    private String remark;
}
