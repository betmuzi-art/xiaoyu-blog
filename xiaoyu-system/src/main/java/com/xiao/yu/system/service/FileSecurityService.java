package com.xiao.yu.system.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * 文件安全服务接口
 */
public interface FileSecurityService {
    void validateFile(MultipartFile file);
    boolean isAllowedFileType(String filename);
    boolean isFileSizeValid(long fileSize);
}
