package com.xiao.yu.content.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 个人专栏实体类
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("tb_personal_column")
public class PersonalColumn {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 专栏名称
     */
    private String name;

    /**
     * 专栏简介
     */
    private String description;

    /**
     * 专栏封面
     */
    private String cover;

    /**
     * 作者ID
     */
    private Long authorId;

    /**
     * 是否公开: 0-私密, 1-公开
     */
    private Boolean isPublic;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
