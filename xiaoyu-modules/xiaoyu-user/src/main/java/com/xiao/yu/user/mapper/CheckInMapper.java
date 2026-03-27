package com.xiao.yu.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiao.yu.user.entity.CheckIn;
import org.apache.ibatis.annotations.Mapper;

/**
 * 签到记录Mapper
 */
@Mapper
public interface CheckInMapper extends BaseMapper<CheckIn> {
}
