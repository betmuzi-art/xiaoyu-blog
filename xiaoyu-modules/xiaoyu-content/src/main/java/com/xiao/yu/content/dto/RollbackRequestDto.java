package com.xiao.yu.content.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 回滚请求 DTO
 */
@Data
public class RollbackRequestDto {
    @NotNull(message = "目标版本号不能为空")
    @Min(value = 1, message = "版本号必须大于 0")
    private Integer targetVersion;

    @Size(max = 500, message = "回滚原因不能超过 500 字")
    private String editReason;
}
