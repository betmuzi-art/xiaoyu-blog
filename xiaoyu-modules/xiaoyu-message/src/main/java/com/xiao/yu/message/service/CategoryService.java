package com.xiao.yu.message.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiao.yu.message.entity.Category;

import java.util.List;

public interface CategoryService extends IService<Category> {
    List<Category> getEnabledCategories();
}
