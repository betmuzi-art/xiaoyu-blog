package com.xiao.yu.content.dto;

import lombok.Data;

@Data
public class AdminAlbumPhotoDTO {

    private Long id;

    private String imageUrl;

    private String title;

    private String category;

    private String location;

    private Integer sortOrder;
}
