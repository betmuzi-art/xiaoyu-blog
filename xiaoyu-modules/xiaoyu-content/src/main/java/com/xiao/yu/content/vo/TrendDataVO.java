package com.xiao.yu.content.vo;

import lombok.Data;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

/**
 * 趋势数据 VO (用于图表)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrendDataVO {
    private String date; // 日期 (yyyy-MM-dd)
    private Long value; // 数值 (如阅读量)
}
