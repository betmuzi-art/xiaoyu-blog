package com.xiao.yu.message.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class MessageDto {
    @NotBlank(message = "留言内容不能为空")
    private String content;
    private Long categoryId;
    private String color;
}
