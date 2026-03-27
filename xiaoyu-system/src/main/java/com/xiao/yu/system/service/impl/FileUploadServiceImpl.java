package com.xiao.yu.system.service.impl;

import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.system.service.FileUploadService;
import com.xiao.yu.system.storage.FileStorageFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileUploadServiceImpl implements FileUploadService {

    private static final long AVATAR_MAX_SIZE = 2L * 1024 * 1024;
    private static final long ARTICLE_IMAGE_MAX_SIZE = 5L * 1024 * 1024;
    private static final long GENERAL_IMAGE_MAX_SIZE = 10L * 1024 * 1024;
    private static final long GENERAL_VIDEO_MAX_SIZE = 80L * 1024 * 1024;
    private static final String JPEG_CONTENT_TYPE = "image/jpeg";
    private static final List<String> ALLOWED_IMAGE_TYPES = List.of(
            JPEG_CONTENT_TYPE,
            "image/jpg",
            "image/png",
            "image/gif",
            "image/webp"
    );
    private static final List<String> COMPRESSIBLE_IMAGE_TYPES = List.of(JPEG_CONTENT_TYPE, "image/png");
    private static final List<String> ALLOWED_VIDEO_TYPES = List.of(
            "video/mp4",
            "video/webm",
            "video/ogg",
            "video/quicktime",
            "video/x-m4v"
    );

    private final FileStorageFactory fileStorageFactory;

    @Override
    public String uploadAvatar(MultipartFile file, Long userId) {
        validateImageFile(file, AVATAR_MAX_SIZE);
        String path = "avatars/avatar_" + userId + "_" + UUID.randomUUID() + ".jpg";

        try (InputStream inputStream = file.getInputStream();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Thumbnails.of(inputStream)
                    .size(400, 400)
                    .outputQuality(0.85)
                    .outputFormat("jpg")
                    .toOutputStream(outputStream);
            return fileStorageFactory.getFileStorageService().upload(
                    new ByteArrayInputStream(outputStream.toByteArray()),
                    path,
                    JPEG_CONTENT_TYPE
            );
        } catch (Exception e) {
            log.error("头像上传失败: userId={}", userId, e);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "头像上传失败");
        }
    }

    @Override
    public String uploadArticleImage(MultipartFile file, Long userId) {
        validateImageFile(file, ARTICLE_IMAGE_MAX_SIZE);
        String extension = getFileExtension(file.getOriginalFilename());
        String path = "articles/article_" + userId + "_" + System.currentTimeMillis() + "_" + UUID.randomUUID() + extension;
        String contentType = file.getContentType();

        try {
            if (contentType != null && COMPRESSIBLE_IMAGE_TYPES.contains(contentType)) {
                try (InputStream inputStream = file.getInputStream();
                     ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
                    Thumbnails.of(inputStream)
                            .scale(1.0)
                            .outputQuality(0.9)
                            .toOutputStream(outputStream);
                    return fileStorageFactory.getFileStorageService().upload(
                            new ByteArrayInputStream(outputStream.toByteArray()),
                            path,
                            contentType
                    );
                }
            }
            return fileStorageFactory.getFileStorageService().upload(file, path);
        } catch (Exception e) {
            log.error("文章图片上传失败: userId={}, path={}", userId, path, e);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "文章图片上传失败");
        }
    }

    @Override
    public String uploadImage(MultipartFile file, String path) {
        validateImageFile(file, GENERAL_IMAGE_MAX_SIZE);
        try {
            return fileStorageFactory.getFileStorageService().upload(file, path);
        } catch (Exception e) {
            log.error("图片上传失败: path={}", path, e);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "图片上传失败");
        }
    }

    @Override
    public String uploadVideo(MultipartFile file, String path) {
        validateVideoFile(file, GENERAL_VIDEO_MAX_SIZE);
        try {
            return fileStorageFactory.getFileStorageService().upload(file, path);
        } catch (Exception e) {
            log.error("视频上传失败: path={}", path, e);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "视频上传失败");
        }
    }

    @Override
    public boolean deleteFile(String fileUrl) {
        if (!StringUtils.hasText(fileUrl)) {
            return false;
        }
        return fileStorageFactory.getFileStorageService().delete(fileUrl);
    }

    @Override
    public void validateImageFile(MultipartFile file, long maxSize) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.FILE_EMPTY);
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase())) {
            throw new BusinessException(ErrorCode.FILE_TYPE_NOT_SUPPORTED, "仅支持上传图片文件（JPEG、PNG、GIF、WebP）");
        }

        if (file.getSize() > maxSize) {
            throw new BusinessException(ErrorCode.FILE_SIZE_EXCEEDED,
                    "图片大小不能超过 " + maxSize / (1024 * 1024) + "MB");
        }
    }

    @Override
    public void validateVideoFile(MultipartFile file, long maxSize) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.FILE_EMPTY);
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_VIDEO_TYPES.contains(contentType.toLowerCase())) {
            throw new BusinessException(ErrorCode.FILE_TYPE_NOT_SUPPORTED, "仅支持上传视频文件（MP4、WebM、Ogg、MOV）");
        }

        if (file.getSize() > maxSize) {
            throw new BusinessException(ErrorCode.FILE_SIZE_EXCEEDED,
                    "视频大小不能超过 " + maxSize / (1024 * 1024) + "MB");
        }
    }

    private String getFileExtension(String filename) {
        if (!StringUtils.hasText(filename)) {
            return ".jpg";
        }

        String safeName = sanitizeFilename(filename);
        int index = safeName.lastIndexOf('.');
        return (index > 0 && index < safeName.length() - 1) ? safeName.substring(index) : ".jpg";
    }

    private String sanitizeFilename(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "";
        }

        String safeName = filename;
        int lastSlash = Math.max(safeName.lastIndexOf('/'), safeName.lastIndexOf('\\'));
        if (lastSlash >= 0) {
            safeName = safeName.substring(lastSlash + 1);
        }

        return safeName.replaceAll("[.]{2,}", "")
                .replaceAll("[/\\\\]", "")
                .replaceAll("[<>:\"|?*]", "");
    }
}
