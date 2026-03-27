package com.xiao.yu.message.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class FriendLinkApplicationSubmitDto {

    @NotBlank(message = "站点名称不能为空")
    @Size(max = 120, message = "站点名称不能超过120个字符")
    private String siteName;

    @NotBlank(message = "站点地址不能为空")
    @Size(max = 255, message = "站点地址不能超过255个字符")
    private String siteUrl;

    @Size(max = 255, message = "Logo 地址不能超过255个字符")
    private String siteLogo;

    @NotBlank(message = "站点简介不能为空")
    @Size(max = 500, message = "站点简介不能超过500个字符")
    private String siteDescription;

    @Size(max = 80, message = "联系人称呼不能超过80个字符")
    private String contactName;

    @NotBlank(message = "联系方式不能为空")
    @Size(max = 120, message = "联系方式不能超过120个字符")
    private String contactEmail;

    @Size(max = 255, message = "RSS 地址不能超过255个字符")
    private String rssUrl;

    @Size(max = 255, message = "标签不能超过255个字符")
    private String tags;

    @Size(max = 500, message = "补充说明不能超过500个字符")
    private String remark;
}
