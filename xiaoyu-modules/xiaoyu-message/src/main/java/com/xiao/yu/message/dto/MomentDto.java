package com.xiao.yu.message.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class MomentDto {

    @NotBlank(message = "说说内容不能为空")
    @Size(max = 300, message = "说说内容不能超过300个字符")
    private String content;
}
