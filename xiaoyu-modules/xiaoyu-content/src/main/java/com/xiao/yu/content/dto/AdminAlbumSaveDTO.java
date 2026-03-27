package com.xiao.yu.content.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AdminAlbumSaveDTO {

    @NotBlank(message = "相册标题不能为空")
    private String title;

    private String subtitle;

    private String description;

    private String coverUrl;

    private String heroImageUrl;

    private String heroVideoUrl;

    private Boolean isPublic;

    private Boolean passwordProtected;

    private String password;

    private Integer sortOrder;

    @Valid
    private List<AdminAlbumPhotoDTO> photos = new ArrayList<>();
}
