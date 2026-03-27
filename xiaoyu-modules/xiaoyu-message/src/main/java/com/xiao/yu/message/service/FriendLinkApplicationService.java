package com.xiao.yu.message.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiao.yu.message.dto.FriendLinkApplicationSubmitDto;
import com.xiao.yu.message.entity.FriendLinkApplication;

public interface FriendLinkApplicationService extends IService<FriendLinkApplication> {

    Long submitApplication(FriendLinkApplicationSubmitDto dto, Long userId);
}
