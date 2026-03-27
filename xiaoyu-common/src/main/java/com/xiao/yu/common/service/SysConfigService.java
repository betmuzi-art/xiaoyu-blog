package com.xiao.yu.common.service;

import java.util.Map;

/**
 * 系统配置服务接口（定义在 common 层，避免跨模块循环依赖）
 * 实现类在 system 模块中
 */
public interface SysConfigService {

    /**
     * 获取某个分组的所有配置
     */
    Map<String, String> getGroupConfig(String group);

    /**
     * 批量保存某个分组的配置
     */
    void saveGroupConfig(String group, Map<String, String> configs);

    /**
     * 获取单个配置值
     */
    String getConfigValue(String group, String key, String defaultValue);
}
