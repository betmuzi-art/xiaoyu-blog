package com.xiao.yu.social.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 群聊消息已读状态实体类
 */
@Data
@TableName("tb_group_message_read")
public class GroupMessageRead {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long messageId;
    private Long groupId;
    private Long userId;
    private LocalDateTime readTime;
}
