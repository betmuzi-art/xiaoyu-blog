package com.xiao.yu.message.vo;

import lombok.Data;

import java.util.List;

@Data
public class MessageVO {
    private Long id;
    private Long userId;
    private String author;
    private String authorColor;
    private String authorAvatarUrl;
    private String content;
    private String category;
    private String color;
    private Integer likes;
    private Integer views;
    private List<String> likedBy;
    private Boolean likedByCurrentUser;
    private String timestamp;
    private List<CommentVO> comments;
    private Integer status;
}
