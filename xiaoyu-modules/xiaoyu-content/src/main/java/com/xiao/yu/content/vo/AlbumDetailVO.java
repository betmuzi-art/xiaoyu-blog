package com.xiao.yu.content.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class AlbumDetailVO {

    private Long id;

    private String title;

    private String subtitle;

    private String description;

    private String coverUrl;

    private String heroImageUrl;

    private String heroVideoUrl;

    private Integer photoCount;

    private Boolean passwordProtected;

    private LocalDateTime createTime;

    private List<AlbumPhotoVO> photos = new ArrayList<>();
}
