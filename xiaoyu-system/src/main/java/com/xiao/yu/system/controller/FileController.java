package com.xiao.yu.system.controller;

import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.exception.ForbiddenException;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.system.service.FileUploadService;
import com.xiao.yu.system.storage.FileStorageFactory;
import com.xiao.yu.system.storage.FileStorageService;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.service.PermissionService;
import com.xiao.yu.user.service.UserLevelPrivilegeService;
import com.xiao.yu.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController extends BaseController {

    private static final String UPLOAD_PERMISSION = "file:upload";

    private final FileUploadService fileUploadService;
    private final UserService userService;
    private final UserLevelPrivilegeService userLevelPrivilegeService;
    private final FileStorageFactory fileStorageFactory;
    private final PermissionService permissionService;

    @PostMapping("/avatar")
    public Result<Map<String, String>> uploadAvatar(@RequestParam("file") MultipartFile file) {
        Long userId = getCurrentUserIdOrThrow();
        ensureCanUploadFile(userId);
        userLevelPrivilegeService.ensureCanUploadImage(userId);

        User user = requireUser(userId);
        deleteAvatarFileIfPresent(user);

        String avatarUrl = fileUploadService.uploadAvatar(file, userId);
        user.setAvatarUrl(avatarUrl);
        userService.updateById(user);
        return Result.success(Map.of("url", avatarUrl));
    }

    @DeleteMapping("/avatar")
    public Result<String> deleteAvatar() {
        Long userId = getCurrentUserIdOrThrow();
        User user = requireUser(userId);

        deleteAvatarFileIfPresent(user);
        user.setAvatarUrl(null);
        userService.updateById(user);
        return Result.success("头像已删除");
    }

    @PostMapping("/article-image")
    public Result<Map<String, String>> uploadArticleImage(@RequestParam("file") MultipartFile file) {
        Long userId = getCurrentUserIdOrThrow();
        ensureCanUploadFile(userId);
        userLevelPrivilegeService.ensureCanUploadImage(userId);

        String imageUrl = fileUploadService.uploadArticleImage(file, userId);
        return Result.success(Map.of("url", imageUrl));
    }

    @PostMapping("/upload")
    public Result<String> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "type", defaultValue = "article") String type) {
        Long userId = getCurrentUserIdOrThrow();
        ensureCanUploadFile(userId);
        userLevelPrivilegeService.ensureCanUploadImage(userId);

        if ("avatar".equalsIgnoreCase(type)) {
            User user = requireUser(userId);
            deleteAvatarFileIfPresent(user);

            String avatarUrl = fileUploadService.uploadAvatar(file, userId);
            user.setAvatarUrl(avatarUrl);
            userService.updateById(user);
            return Result.success(avatarUrl);
        }

        return Result.success(fileUploadService.uploadArticleImage(file, userId));
    }

    @GetMapping("/storage-info")
    public Result<Map<String, Object>> getStorageInfo() {
        FileStorageService storageService = fileStorageFactory.getFileStorageService();
        String storageClassName = storageService.getClass().getSimpleName();
        return Result.success(Map.of(
                "storageClass", storageClassName,
                "isOss", storageClassName.contains("Oss"),
                "isLocal", storageClassName.contains("Local")
        ));
    }

    private User requireUser(Long userId) {
        User user = userService.getById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        return user;
    }

    private void deleteAvatarFileIfPresent(User user) {
        if (StringUtils.hasText(user.getAvatarUrl())) {
            fileUploadService.deleteFile(user.getAvatarUrl());
        }
    }

    private void ensureCanUploadFile(Long userId) {
        if (!permissionService.hasPermission(userId, UPLOAD_PERMISSION)) {
            throw new ForbiddenException("当前角色无文件上传权限");
        }
    }
}
