package com.xiao.yu.user.service;

import com.xiao.yu.user.vo.CheckInVO;

/**
 * 签到服务接口
 */
public interface CheckInService {
    CheckInVO checkIn(Long userId);
    CheckInVO getCheckInInfo(Long userId);
    boolean hasCheckedInToday(Long userId);
}
