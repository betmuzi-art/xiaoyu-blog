package com.xiao.yu.message.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiao.yu.message.entity.Category;
import com.xiao.yu.message.mapper.CategoryMapper;
import com.xiao.yu.message.service.CategoryService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    @Override
    public List<Category> getEnabledCategories() {
        QueryWrapper<Category> wrapper = new QueryWrapper<>();
        wrapper.eq("is_enabled", true).orderByAsc("sort_order");
        return baseMapper.selectList(wrapper);
    }
}
