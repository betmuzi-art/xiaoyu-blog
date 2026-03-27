package com.xiao.yu.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiao.yu.system.entity.StorageConfig;

import java.util.List;

/**
 * 存储配置服务接口
 */
public interface StorageConfigService extends IService<StorageConfig> {
    List<StorageConfig> listAll();
    StorageConfig getActiveConfig();
    void saveConfig(StorageConfig config);
    void activateConfig(Long id);
    void deleteConfig(Long id);
    boolean testConnection(StorageConfig config);
}
