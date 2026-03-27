package com.xiao.yu.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiao.yu.system.entity.StorageConfig;
import com.xiao.yu.system.mapper.StorageConfigMapper;
import com.xiao.yu.system.service.StorageConfigService;
import com.xiao.yu.system.storage.FileStorageFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageConfigServiceImpl extends ServiceImpl<StorageConfigMapper, StorageConfig>
        implements StorageConfigService {

    @Lazy
    private final FileStorageFactory fileStorageFactory;

    @Override
    public List<StorageConfig> listAll() {
        return list(new LambdaQueryWrapper<StorageConfig>().orderByDesc(StorageConfig::getIsActive));
    }

    @Override
    public StorageConfig getActiveConfig() {
        return getOne(new LambdaQueryWrapper<StorageConfig>().eq(StorageConfig::getIsActive, true));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveConfig(StorageConfig config) {
        if (config.getId() != null) { updateById(config); }
        else { if (config.getIsActive() == null) config.setIsActive(false); save(config); }
        if (Boolean.TRUE.equals(config.getIsActive())) fileStorageFactory.refresh();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void activateConfig(Long id) {
        StorageConfig config = getById(id);
        if (config == null) throw new IllegalArgumentException("存储配置不存在");
        update(new LambdaUpdateWrapper<StorageConfig>().set(StorageConfig::getIsActive, false));
        config.setIsActive(true);
        updateById(config);
        fileStorageFactory.refresh();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteConfig(Long id) {
        StorageConfig config = getById(id);
        if (config == null) throw new IllegalArgumentException("存储配置不存在");
        if (Boolean.TRUE.equals(config.getIsActive())) throw new IllegalArgumentException("不能删除当前启用的存储配置");
        removeById(id);
    }

    @Override
    public boolean testConnection(StorageConfig config) {
        try { return fileStorageFactory.testConnection(config); }
        catch (Exception e) { log.warn("存储配置连接测试失败: {}", e.getMessage()); return false; }
    }
}
