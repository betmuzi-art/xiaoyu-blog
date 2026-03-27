package com.xiao.yu.system.service;

import org.springframework.web.multipart.MultipartFile;

public interface FileUploadService {
    String uploadAvatar(MultipartFile file, Long userId);
    String uploadArticleImage(MultipartFile file, Long userId);
    String uploadImage(MultipartFile file, String path);
    String uploadVideo(MultipartFile file, String path);
    boolean deleteFile(String fileUrl);
    void validateImageFile(MultipartFile file, long maxSize);
    void validateVideoFile(MultipartFile file, long maxSize);
}
