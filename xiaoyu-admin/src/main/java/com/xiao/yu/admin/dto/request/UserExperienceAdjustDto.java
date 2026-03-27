package com.xiao.yu.admin.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理端用户经验调整请求 DTO
 * 用于给指定用户增加或扣减经验值
 */
@Data
public class UserExperienceAdjustDto {

    /**
     * 调整类型：ADD / DEDUCT
     */
    @Pattern(regexp = "ADD|DEDUCT", message = "调整类型必须为 ADD 或 DEDUCT")
    private String type;

    /**
     * 本次调整的经验值
     */
    @NotNull(message = "经验值不能为空")
    @Min(value = 1, message = "经验值必须大于 0")
    @Max(value = 1000000, message = "单次调整经验不能超过 1000000")
    private Integer amount;

    /**
     * 备注
     */
    @Size(max = 200, message = "备注长度不能超过200")
    private String remark;
}
