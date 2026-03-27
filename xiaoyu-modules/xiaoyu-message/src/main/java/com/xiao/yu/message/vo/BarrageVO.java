package com.xiao.yu.message.vo;

import lombok.Data;

@Data
public class BarrageVO {

    private Long id;

    private Long userId;

    private String content;

    private String author;

    private String authorColor;

    private String authorAvatarUrl;

    private String timestamp;
}
