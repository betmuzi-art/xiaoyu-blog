package com.xiao.yu.content.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 内容版本历史实体类
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("tb_content_version")
public class ContentVersion {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 内容类型: ARTICLE, MESSAGE */
    private String contentType;

    /** 关联内容 ID */
    private Long contentId;

    /** 版本号，从 1 开始递增 */
    private Integer versionNumber;

    /** 文章标题（仅文章类型） */
    private String title;

    /** Markdown 内容（文章使用 Markdown，留言使用纯文本） */
    private String contentMd;

    /** HTML 内容（仅文章类型） */
    private String contentHtml;

    /** 编辑者 ID */
    private Long editorId;

    /** 编辑原因 */
    private String editReason;

    /** 是否为回滚操作 */
    private Boolean isRollback;

    /** 回滚目标版本号（回滚时记录） */
    private Integer rollbackFromVersion;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
