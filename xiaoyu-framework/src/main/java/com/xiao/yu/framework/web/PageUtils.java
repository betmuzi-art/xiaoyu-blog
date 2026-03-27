package com.xiao.yu.framework.web;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.common.result.PageResult;

/**
 * 分页工具类
 * 用于转换 MyBatis-Plus 的 Page 对象到通用的 PageResult
 */
public class PageUtils {

    private PageUtils() {
        throw new UnsupportedOperationException("工具类不允许实例化");
    }

    /**
     * 从 MyBatis-Plus 的 Page 对象转换为 PageResult
     */
    public static <T> PageResult<T> toPageResult(Page<T> page) {
        PageResult<T> result = new PageResult<>();
        result.setRecords(page.getRecords());
        result.setTotal(page.getTotal());
        result.setCurrent(page.getCurrent());
        result.setSize(page.getSize());
        result.setPages(page.getPages());
        result.setHasPrevious(page.hasPrevious());
        result.setHasNext(page.hasNext());
        return result;
    }
}
