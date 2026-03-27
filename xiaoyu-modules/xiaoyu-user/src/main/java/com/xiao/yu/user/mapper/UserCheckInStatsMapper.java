package com.xiao.yu.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.user.entity.UserCheckInStats;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户签到统计Mapper
 */
@Mapper
public interface UserCheckInStatsMapper extends BaseMapper<UserCheckInStats> {
}
