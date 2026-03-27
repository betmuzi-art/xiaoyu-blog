package com.xiao.yu.content.vo;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * 创作者数据概览 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreatorStatsVO {
    private Long totalViews; // 总阅读量
    private Long totalLikes; // 总点赞数
    private Long totalFans; // 总粉丝数
    private Integer articleCount; // 文章总数
}
