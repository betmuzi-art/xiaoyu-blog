package com.xiao.yu.system.vo.adminchat;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminGroupDetailVO {
    private Long id;
    private String name;
    private Long ownerId;
    private String ownerNickname;
    private String avatarUrl;
    private String description;
    private Integer maxMembers;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Long memberCount;
}
