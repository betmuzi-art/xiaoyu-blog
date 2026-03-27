package com.xiao.yu.user.service;

import com.xiao.yu.user.vo.LevelConfigVO;
import com.xiao.yu.user.vo.UserLevelVO;

import java.util.List;

/**
 * 用户等级服务接口
 */
public interface UserLevelService {
    UserLevelVO getUserLevelInfo(Long userId);
    boolean checkAndUpgradeLevel(Long userId);
    boolean syncUserLevel(Long userId);
    List<LevelConfigVO> getAllLevelConfigs();
    LevelConfigVO getLevelConfig(Integer level);
}
