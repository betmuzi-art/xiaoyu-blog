package com.xiao.yu.system.storage;

import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;

/**
 * 文件存储服务接口
 */
public interface FileStorageService {
    String upload(MultipartFile file, String path) throws Exception;
    String upload(InputStream inputStream, String path, String contentType) throws Exception;
    boolean delete(String fileUrl);
    boolean exists(String fileUrl);
    String getFileUrl(String path);
}
