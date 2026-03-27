package com.xiao.yu.message.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.message.entity.Category;
import com.xiao.yu.message.service.CategoryService;
import com.xiao.yu.framework.web.BaseController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/category")
public class CategoryController extends BaseController {

    @Autowired
    private CategoryService categoryService;

    @GetMapping("/list")
    public Result<List<Category>> list() {
        List<Category> categories = categoryService.getEnabledCategories();
        return Result.success(categories);
    }
}
