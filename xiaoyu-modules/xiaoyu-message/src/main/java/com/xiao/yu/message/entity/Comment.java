package com.xiao.yu.message.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tb_comment")
public class Comment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long messageId;
    private Long userId;
    private String content;

    @TableField(fill = FieldFill.DEFAULT)
    private Integer status;

    private String quoteContent;
    private String quoteAuthor;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
