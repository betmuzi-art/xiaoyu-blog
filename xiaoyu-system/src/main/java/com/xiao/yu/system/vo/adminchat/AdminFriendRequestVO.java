package com.xiao.yu.system.vo.adminchat;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminFriendRequestVO {
    private Long id;
    private Long fromUserId;
    private Long toUserId;
    private String message;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private String fromUserNickname;
    private String toUserNickname;
}
