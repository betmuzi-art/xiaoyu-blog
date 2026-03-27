package com.xiao.yu.content.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class AdminAlbumVO {

    private Long id;

    private String title;

    private String subtitle;

    private String description;

    private String coverUrl;

    private String heroImageUrl;

    private String heroVideoUrl;

    private Boolean isPublic;

    private Boolean passwordProtected;

    private Boolean hasPassword;

    private Integer sortOrder;

    private Integer photoCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private List<AlbumPhotoVO> photos = new ArrayList<>();
}
