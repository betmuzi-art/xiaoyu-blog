package com.xiao.yu.user.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileDto {
    @Size(max = 20, message = "昵称长度不能超过20")
    private String nickname;
    private String avatarColor;
    @Size(max = 255, message = "avatarUrl length must be <= 255")
    private String avatarUrl;
    @Size(max = 100, message = "个性签名不能超过100个字符")
    private String signature;
}
