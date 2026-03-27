package com.xiao.yu.admin.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户管理请求DTO
 */
@Data
public class UserManageDto {
    /**
     * 用户名
     */
    @NotBlank(message = "用户名不能为空", groups = Create.class)
    @Size(min = 2, max = 20, message = "用户名长度需在2-20之间")
    private String username;

    /**
     * 昵称
     */
    @Size(max = 20, message = "昵称长度不能超过20")
    private String nickname;

    /**
     * 密码
     */
    @NotBlank(message = "密码不能为空", groups = Create.class)
    @Size(min = 6, max = 32, message = "密码长度需在6-32之间")
    private String password;

    /**
     * 角色代码
     */
    @Size(max = 50, message = "角色代码长度不能超过50")
    private String roleCode;

    /**
     * 创建操作校验组
     */
    public interface Create {}

    /**
     * 更新操作校验组
     */
    public interface Update {}
}
