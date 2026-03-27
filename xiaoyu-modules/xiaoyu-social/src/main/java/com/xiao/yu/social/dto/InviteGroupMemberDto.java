package com.xiao.yu.social.dto;

import lombok.Data;

import java.util.List;

/**
 * 邀请群成员 DTO
 */
@Data
public class InviteGroupMemberDto {
    
    private List<Long> userIds;
}
