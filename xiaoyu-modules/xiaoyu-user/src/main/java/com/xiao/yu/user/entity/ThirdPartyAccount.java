package com.xiao.yu.user.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 第三方账号绑定实体类
 */
@Data
@TableName("third_party_account")
public class ThirdPartyAccount {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String providerType;
    private String providerUserId;
    private String providerNickname;
    private String providerAvatarUrl;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
