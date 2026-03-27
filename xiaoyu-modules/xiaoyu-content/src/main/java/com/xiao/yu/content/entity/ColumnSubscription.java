package com.xiao.yu.content.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 专栏订阅实体类
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("tb_column_subscription")
public class ColumnSubscription {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 专栏ID
     */
    private Long columnId;

    /**
     * 订阅者用户ID
     */
    private Long userId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
