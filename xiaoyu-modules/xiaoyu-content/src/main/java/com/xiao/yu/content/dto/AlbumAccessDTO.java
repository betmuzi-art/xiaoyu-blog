package com.xiao.yu.content.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AlbumAccessDTO {

    @NotBlank(message = "访问密码不能为空")
    private String password;
}
