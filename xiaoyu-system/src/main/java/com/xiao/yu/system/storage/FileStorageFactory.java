package com.xiao.yu.system.storage;

import com.xiao.yu.common.enums.StorageType;
import com.xiao.yu.system.entity.StorageConfig;
import com.xiao.yu.system.mapper.StorageConfigMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

@Slf4j
@Component
public class FileStorageFactory {

    @Value("${file.storage.type:local}")
    private String defaultStorageType;

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private StorageConfigMapper storageConfigMapper;

    private volatile FileStorageService fileStorageService;

    @PostConstruct
    public void init() { refresh(); }

    public synchronized void refresh() {
        try {
            StorageConfig dbConfig = storageConfigMapper.selectOne(
                    new LambdaQueryWrapper<StorageConfig>().eq(StorageConfig::getIsActive, true));
            if (dbConfig != null) initFromDbConfig(dbConfig);
            else initFromYmlConfig();
        } catch (Exception e) {
            log.warn("从数据库加载存储配置失败，使用yml配置: {}", e.getMessage());
            initFromYmlConfig();
        }
    }

    private void initFromDbConfig(StorageConfig config) {
        StorageType type = StorageType.fromCode(config.getStorageType());
        switch (type) {
            case ALIYUN_OSS: fileStorageService = new DynamicAliyunOssStorageService(config); break;
            case TENCENT_COS: fileStorageService = new DynamicTencentCosStorageService(config); break;
            case QINIU: fileStorageService = new DynamicQiniuStorageService(config); break;
            default:
                LocalFileStorageService localService = applicationContext.getBean("localFileStorageService", LocalFileStorageService.class);
                if (config.getLocalPath() != null && !config.getLocalPath().isEmpty()) localService.setUploadPath(config.getLocalPath());
                if (config.getLocalUrlPrefix() != null && !config.getLocalUrlPrefix().isEmpty()) localService.setUrlPrefix(config.getLocalUrlPrefix());
                fileStorageService = localService;
        }
    }

    private void initFromYmlConfig() {
        StorageType type = StorageType.fromCode(defaultStorageType);
        if (type == StorageType.ALIYUN_OSS && applicationContext.containsBean("aliyunOssStorageService")) {
            fileStorageService = applicationContext.getBean("aliyunOssStorageService", FileStorageService.class);
        } else {
            fileStorageService = applicationContext.getBean("localFileStorageService", FileStorageService.class);
        }
    }

    public FileStorageService getFileStorageService() { return fileStorageService; }

    public boolean testConnection(StorageConfig config) {
        StorageType type = StorageType.fromCode(config.getStorageType());
        switch (type) {
            case LOCAL: return true;
            case ALIYUN_OSS: return new DynamicAliyunOssStorageService(config).testConnection();
            case TENCENT_COS: return new DynamicTencentCosStorageService(config).testConnection();
            case QINIU: return new DynamicQiniuStorageService(config).testConnection();
            default: return false;
        }
    }
}
