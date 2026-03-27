package com.xiao.yu.social.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发送好友请求 DTO
 */
@Data
public class SendFriendRequestDto {
    
    @NotNull(message = "目标用户ID不能为空")
    private Long toUserId;
    
    @Size(max = 100, message = "申请留言不能超过100个字符")
    private String message;
}
