package com.xiao.yu.admin.service;

import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.system.entity.StorageConfig;
import com.xiao.yu.system.service.FileUploadService;
import com.xiao.yu.system.service.StorageConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 管理端存储配置服务
 * 负责存储配置管理、连通性测试以及管理端通用图片上传
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminStorageService {

    private final StorageConfigService storageConfigService;
    private final FileUploadService fileUploadService;

    /**
     * 查询全部存储配置
     * @return 存储配置列表
     */
    public List<StorageConfig> getStorageConfigs() {
        return storageConfigService.listAll();
    }

    /**
     * 获取当前生效配置，并对敏感字段做脱敏
     * @return 存储配置
     */
    public StorageConfig getActiveStorageConfig() {
        StorageConfig config = storageConfigService.getActiveConfig();
        if (config != null) {
            config = maskSensitiveFields(config);
        }
        return config;
    }

    /**
     * 新增或更新存储配置
     * @param config 存储配置
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveStorageConfig(StorageConfig config) {
        try {
            storageConfigService.saveConfig(config);
        } catch (Exception e) {
            throw new BusinessException(e.getMessage());
        }
    }

    /**
     * 启用指定存储配置
     * @param id 配置ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void activateStorageConfig(Long id) {
        try {
            storageConfigService.activateConfig(id);
        } catch (Exception e) {
            throw new BusinessException(e.getMessage());
        }
    }

    /**
     * 删除存储配置
     * @param id 配置ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteStorageConfig(Long id) {
        try {
            storageConfigService.deleteConfig(id);
        } catch (Exception e) {
            throw new BusinessException(e.getMessage());
        }
    }

    /**
     * 测试存储配置连通性
     * @param config 存储配置
     * @return 测试结果
     */
    public Map<String, Object> testStorageConfig(StorageConfig config) {
        Map<String, Object> result = new HashMap<>();
        boolean success = storageConfigService.testConnection(config);
        result.put("success", success);
        result.put("message", success ? "连接成功" : "连接失败，请检查配置");
        return result;
    }

    /**
     * 管理端图片上传
     * 使用 UUID 文件名避免路径穿越及同名覆盖风险
     * @param file 图片文件
     * @return 上传结果
     */
    public Map<String, String> uploadImage(MultipartFile file) {
        try {
            String originalFilename = file.getOriginalFilename();
            String extension = getFileExtension(originalFilename);
            String pathValue = "system/" + UUID.randomUUID() + extension;

            String url = fileUploadService.uploadImage(file, pathValue);
            Map<String, String> result = new HashMap<>();
            result.put("url", url);
            return result;
        } catch (IllegalArgumentException e) {
            throw new BusinessException(e.getMessage());
        } catch (Exception e) {
            log.error("管理员图片上传失败: {}", e.getMessage(), e);
            throw new BusinessException("上传失败: " + e.getMessage());
        }
    }

    /**
     * 管理端视频上传
     * @param file 视频文件
     * @return 上传结果
     */
    public Map<String, String> uploadVideo(MultipartFile file) {
        try {
            String originalFilename = file.getOriginalFilename();
            String extension = getVideoExtension(originalFilename);
            String pathValue = "system/video/" + UUID.randomUUID() + extension;

            String url = fileUploadService.uploadVideo(file, pathValue);
            Map<String, String> result = new HashMap<>();
            result.put("url", url);
            return result;
        } catch (IllegalArgumentException e) {
            throw new BusinessException(e.getMessage());
        } catch (Exception e) {
            log.error("管理员视频上传失败: {}", e.getMessage(), e);
            throw new BusinessException("上传失败: " + e.getMessage());
        }
    }

    /**
     * 从原始文件名中提取并校验扩展名，仅允许常见图片类型
     * @param filename 文件名
     * @return 文件扩展名
     */
    private String getFileExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            return ".jpg";
        }

        String safeName = filename;
        int lastSlash = Math.max(safeName.lastIndexOf('/'), safeName.lastIndexOf('\\'));
        if (lastSlash >= 0) {
            safeName = safeName.substring(lastSlash + 1);
        }

        int lastDot = safeName.lastIndexOf('.');
        if (lastDot > 0 && lastDot < safeName.length() - 1) {
            String ext = safeName.substring(lastDot).toLowerCase();
            if (ext.matches("\\.(jpg|jpeg|png|gif|webp)")) {
                return ext;
            }
        }
        return ".jpg";
    }

    /**
     * 从原始文件名中提取并校验扩展名，仅允许常见视频类型
     * @param filename 文件名
     * @return 文件扩展名
     */
    private String getVideoExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            return ".mp4";
        }

        String safeName = filename;
        int lastSlash = Math.max(safeName.lastIndexOf('/'), safeName.lastIndexOf('\\'));
        if (lastSlash >= 0) {
            safeName = safeName.substring(lastSlash + 1);
        }

        int lastDot = safeName.lastIndexOf('.');
        if (lastDot > 0 && lastDot < safeName.length() - 1) {
            String ext = safeName.substring(lastDot).toLowerCase();
            if (ext.matches("\\.(mp4|webm|ogg|mov|m4v)")) {
                return ext;
            }
        }
        return ".mp4";
    }

    /**
     * 脱敏 AccessKey/SecretKey，避免密钥明文透出到前端
     * @param config 存储配置
     * @return 脱敏后的存储配置
     */
    private StorageConfig maskSensitiveFields(StorageConfig config) {
        if (config.getAccessKey() != null && config.getAccessKey().length() > 6) {
            String ak = config.getAccessKey();
            config.setAccessKey(ak.substring(0, 3) + "****" + ak.substring(ak.length() - 3));
        }
        if (config.getSecretKey() != null && config.getSecretKey().length() > 6) {
            String sk = config.getSecretKey();
            config.setSecretKey(sk.substring(0, 3) + "****" + sk.substring(sk.length() - 3));
        }
        return config;
    }
}
