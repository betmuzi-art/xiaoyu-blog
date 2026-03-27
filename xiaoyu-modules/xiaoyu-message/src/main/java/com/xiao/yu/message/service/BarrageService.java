package com.xiao.yu.message.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiao.yu.message.dto.BarrageDto;
import com.xiao.yu.message.entity.Barrage;
import com.xiao.yu.message.vo.BarrageVO;

import java.util.List;

public interface BarrageService extends IService<Barrage> {

    List<BarrageVO> getLatestBarrages(Integer limit);

    BarrageVO createBarrage(BarrageDto dto, Long userId);
}
