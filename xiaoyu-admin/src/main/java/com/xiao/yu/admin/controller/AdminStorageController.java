package com.xiao.yu.admin.controller;

import com.xiao.yu.admin.service.AdminStorageService;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.system.entity.StorageConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 管理端存储控制器。
 * 提供存储配置管理、连通性测试和通用图片上传接口。
 */
@Slf4j
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminStorageController extends BaseController {

    private final AdminStorageService adminStorageService;

    /**
     * 获取全部存储配置
     * @return 存储配置列表
     */
    @GetMapping("/storage-configs")
    public Result<List<StorageConfig>> getStorageConfigs() {
        return Result.success(adminStorageService.getStorageConfigs());
    }

    /**
     * 获取当前启用的存储配置（已脱敏）
     * @return 存储配置信息
     */
    @GetMapping("/storage-configs/active")
    public Result<StorageConfig> getActiveStorageConfig() {
        return Result.success(adminStorageService.getActiveStorageConfig());
    }

    /**
     * 新增或更新存储配置
     * @param config 存储配置信息
     * @return 操作结果
     */
    @PostMapping("/storage-configs")
    public Result<Void> saveStorageConfig(@RequestBody StorageConfig config) {
        adminStorageService.saveStorageConfig(config);
        return Result.success(null);
    }

    /**
     * 启用指定存储配置
     * @param id 配置ID
     * @return 操作结果
     */
    @PutMapping("/storage-configs/{id}/activate")
    public Result<Void> activateStorageConfig(@PathVariable Long id) {
        adminStorageService.activateStorageConfig(id);
        return Result.success(null);
    }

    /**
     * 删除存储配置
     * @param id 配置ID
     * @return 删除结果
     */
    @DeleteMapping("/storage-configs/{id}")
    public Result<Void> deleteStorageConfig(@PathVariable Long id) {
        adminStorageService.deleteStorageConfig(id);
        return Result.success(null);
    }

    /**
     * 测试存储配置连通性
     * @param config 存储配置信息
     * @return 测试结果
     */
    @PostMapping("/storage-configs/test")
    public Result<Map<String, Object>> testStorageConfig(@RequestBody StorageConfig config) {
        return Result.success(adminStorageService.testStorageConfig(config));
    }

    /**
     * 管理端通用图片上传（例如站点 Logo）
     * @param file 图片文件
     * @return 上传结果
     */
    @PostMapping("/upload-image")
    public Result<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
        return Result.success(adminStorageService.uploadImage(file));
    }

    /**
     * 管理端通用视频上传（例如相册横幅视频）
     * @param file 视频文件
     * @return 上传结果
     */
    @PostMapping("/upload-video")
    public Result<Map<String, String>> uploadVideo(@RequestParam("file") MultipartFile file) {
        return Result.success(adminStorageService.uploadVideo(file));
    }
}
