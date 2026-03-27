package com.xiao.yu.content.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiao.yu.content.entity.Tag;

import java.util.List;

/**
 * 标签服务接口
 */
public interface TagService extends IService<Tag> {

    /**
     * 获取热门标签
     *
     * @param limit 数量限制
     * @return 标签列表
     */
    List<Tag> getHotTags(Integer limit);

    /**
     * 创建标签（如果不存在）
     *
     * @param name 标签名称
     * @return 标签实体
     */
    Tag createTag(String name);

    /**
     * 根据名称批量创建或获取标签
     *
     * @param names 标签名称列表
     * @return 标签列表
     */
    List<Tag> getOrCreateTags(List<String> names);
}
