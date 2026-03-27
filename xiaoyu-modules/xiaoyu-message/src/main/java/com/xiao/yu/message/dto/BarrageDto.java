package com.xiao.yu.message.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BarrageDto {

    @NotBlank(message = "弹幕内容不能为空")
    @Size(max = 80, message = "弹幕内容不能超过80个字符")
    private String content;
}
