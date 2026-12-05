package com.xiao.yu.ai.vo;

import lombok.Builder;
import lombok.Data;

/**
 * AI 聊天伴侣资料，供前端在会话列表展示
 */
@Data
@Builder
public class AiCompanionProfileVO {

    /** 是否启用（关闭时前端不显示入口） */
    private boolean enabled;

    /** 机器人昵称 */
    private String name;

    /** 机器人头像 */
    private String avatarUrl;

    /** 一句话简介 */
    private String description;
}
