package com.xiao.yu.content.vo;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 内容版本历史 VO
 */
@Data
public class ContentVersionVO {
    private Long id;
    private String contentType;
    private Long contentId;
    private Integer versionNumber;
    private String title;
    private String contentMd;
    private String contentHtml;
    private Long editorId;
    private String editorNickname;
    private String editorAvatar;
    private String editReason;
    private Boolean isRollback;
    private Integer rollbackFromVersion;
    private LocalDateTime createTime;
}
