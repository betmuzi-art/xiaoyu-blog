package com.xiao.yu.message.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("tb_message_like")
public class MessageLike {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long messageId;
    private Long userId;
}
