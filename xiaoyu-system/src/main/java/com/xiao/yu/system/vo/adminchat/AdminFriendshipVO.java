package com.xiao.yu.system.vo.adminchat;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminFriendshipVO {
    private Long id;
    private Long userId;
    private Long friendId;
    private String remark;
    private LocalDateTime createTime;
    private String userNickname;
    private String friendNickname;
}
