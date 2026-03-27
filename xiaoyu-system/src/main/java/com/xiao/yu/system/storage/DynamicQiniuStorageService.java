package com.xiao.yu.system.storage;

import com.xiao.yu.system.entity.StorageConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

@Slf4j
public class DynamicQiniuStorageService implements FileStorageService {

    private final StorageConfig config;

    public DynamicQiniuStorageService(StorageConfig config) { this.config = config; }

    @Override public String upload(MultipartFile file, String path) throws Exception { return upload(file.getInputStream(), path, file.getContentType()); }
    @Override public String upload(InputStream inputStream, String path, String contentType) throws Exception { throw new UnsupportedOperationException("七牛云存储暂未实现"); }
    @Override public boolean delete(String fileUrl) { throw new UnsupportedOperationException("七牛云存储暂未实现"); }
    @Override public boolean exists(String fileUrl) { return false; }

    @Override
    public String getFileUrl(String path) {
        if (config.getCustomDomain() != null && !config.getCustomDomain().isEmpty()) {
            String domain = config.getCustomDomain();
            if (!domain.endsWith("/")) domain += "/";
            return domain + path;
        }
        return path;
    }

    public boolean testConnection() { return false; }
}
