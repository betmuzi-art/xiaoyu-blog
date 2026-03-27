package com.xiao.yu.content.vo;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章评论 VO
 */
@Data
public class ArticleCommentVO {

    private Long id;
    private Long articleId;
    private Long userId;
    private String username;
    private String nickname;
    private String avatarUrl;
    private String avatarColor;
    private Integer userLevel;
    
    private Long parentId;
    private String content;
    private Integer likes;
    private Boolean isDeleted;
    
    /**
     * 审核状态：0=待审核, 1=已通过, 2=已拒绝
     */
    private Integer status;
    
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    
    /**
     * 当前用户是否点赞了该评论
     */
    private Boolean hasLiked;

    /**
     * 回复目标用户昵称（当回复的是子评论时显示 "回复 @xxx"）
     */
    private String replyToNickname;
    
    /**
     * 子评论列表（嵌套回复）
     */
    private List<ArticleCommentVO> replies;
}
