package com.xiao.yu.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.user.entity.UserLevelLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户等级变更记录Mapper
 */
@Mapper
public interface UserLevelLogMapper extends BaseMapper<UserLevelLog> {
}
