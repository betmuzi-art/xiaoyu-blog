package com.xiao.yu.social.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 创建群组 DTO
 */
@Data
public class CreateGroupDto {
    
    @NotBlank(message = "群组名称不能为空")
    @Size(max = 30, message = "群组名称不能超过30个字符")
    private String name;
    
    @Size(max = 200, message = "群组描述不能超过200个字符")
    private String description;
    
    private String avatarUrl;
}
