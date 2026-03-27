package com.xiao.yu.common.result;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 通用分页结果类
 * 符合 Swagger/OpenAPI 标准的强类型分页返回结构
 * 
 * @param <T> 数据类型
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {

    /**
     * 简化构造函数（用于兼容旧代码）
     *
     * @param total   总记录数
     * @param pages   总页数
     * @param records 数据列表
     */
    public PageResult(Long total, Long pages, List<T> records) {
        this.total = total;
        this.pages = pages;
        this.records = records;
        this.current = 1L;
        this.size = records != null ? (long) records.size() : 10L;
        this.hasPrevious = false;
        this.hasNext = pages != null && pages > 1;
    }

    /**
     * 数据列表
     */
    private List<T> records;

    /**
     * 总记录数
     */
    private Long total;

    /**
     * 当前页码
     */
    private Long current;

    /**
     * 每页大小
     */
    private Long size;

    /**
     * 总页数
     */
    private Long pages;

    /**
     * 是否有上一页
     */
    private Boolean hasPrevious;

    /**
     * 是否有下一页
     */
    private Boolean hasNext;

    /**
     * 创建空的分页结果
     * 
     * @param <E> 数据类型
     * @return 空的 PageResult 对象
     */
    public static <E> PageResult<E> empty() {
        PageResult<E> result = new PageResult<>();
        result.setRecords(List.of());
        result.setTotal(0L);
        result.setCurrent(1L);
        result.setSize(10L);
        result.setPages(0L);
        result.setHasPrevious(false);
        result.setHasNext(false);
        return result;
    }

    /**
     * 创建空的分页结果（指定页码和大小）
     * 
     * @param current 当前页码
     * @param size    每页大小
     * @param <E>     数据类型
     * @return 空的 PageResult 对象
     */
    public static <E> PageResult<E> empty(long current, long size) {
        PageResult<E> result = new PageResult<>();
        result.setRecords(List.of());
        result.setTotal(0L);
        result.setCurrent(current);
        result.setSize(size);
        result.setPages(0L);
        result.setHasPrevious(false);
        result.setHasNext(false);
        return result;
    }

    /**
     * 从分页查询结果快速构建（通用版本，不依赖特定分页框架）
     *
     * @param records     数据列表
     * @param total       总记录数
     * @param current     当前页码
     * @param size        每页大小
     * @param pages       总页数
     * @param hasPrevious 是否有上一页
     * @param hasNext     是否有下一页
     * @param <E>         数据类型
     * @return PageResult 对象
     */
    public static <E> PageResult<E> of(List<E> records, long total, long current,
                                        long size, long pages,
                                        boolean hasPrevious, boolean hasNext) {
        PageResult<E> result = new PageResult<>();
        result.setRecords(records);
        result.setTotal(total);
        result.setCurrent(current);
        result.setSize(size);
        result.setPages(pages);
        result.setHasPrevious(hasPrevious);
        result.setHasNext(hasNext);
        return result;
    }
}
