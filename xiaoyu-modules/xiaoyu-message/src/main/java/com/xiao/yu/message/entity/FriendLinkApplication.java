package com.xiao.yu.message.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tb_friend_link_application")
public class FriendLinkApplication {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String siteName;

    private String siteUrl;

    private String siteLogo;

    private String siteDescription;

    private String contactName;

    private String contactEmail;

    private String rssUrl;

    private String tags;

    private String remark;

    private Integer status;

    private Boolean imported;

    private Long reviewedBy;

    private LocalDateTime reviewedTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
