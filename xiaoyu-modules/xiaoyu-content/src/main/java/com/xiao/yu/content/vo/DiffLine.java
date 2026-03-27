package com.xiao.yu.content.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 差异行
 */
@Data
@AllArgsConstructor
public class DiffLine {
    /** 变更类型: EQUAL, INSERT, DELETE */
    private String changeType;
    /** 原始行号（DELETE/EQUAL 时有值） */
    private Integer oldLineNumber;
    /** 新行号（INSERT/EQUAL 时有值） */
    private Integer newLineNumber;
    /** 行内容 */
    private String content;
}
