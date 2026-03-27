package com.xiao.yu.message.vo;

import lombok.Data;

@Data
public class CommentVO {
    private Long id;
    private Long userId;
    private String author;
    private String authorColor;
    private String authorAvatarUrl;
    private String content;
    private String timestamp;
    private QuoteVO quote;
    private Integer status;
}
