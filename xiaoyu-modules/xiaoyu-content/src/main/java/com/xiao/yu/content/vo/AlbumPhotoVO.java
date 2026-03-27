package com.xiao.yu.content.vo;

import lombok.Data;

@Data
public class AlbumPhotoVO {

    private Long id;

    private String imageUrl;

    private String title;

    private String category;

    private String location;

    private Integer sortOrder;
}
