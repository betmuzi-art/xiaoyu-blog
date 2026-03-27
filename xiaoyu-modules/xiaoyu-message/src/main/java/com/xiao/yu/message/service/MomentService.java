package com.xiao.yu.message.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.xiao.yu.message.dto.MomentDto;
import com.xiao.yu.message.entity.Moment;
import com.xiao.yu.message.vo.MomentVO;

public interface MomentService extends IService<Moment> {

    Page<MomentVO> getMomentPage(Integer page, Integer pageSize);

    MomentVO createMoment(MomentDto dto, Long userId);

    boolean deleteMoment(Long momentId, Long userId);
}
