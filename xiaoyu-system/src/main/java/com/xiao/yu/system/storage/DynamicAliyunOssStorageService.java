package com.xiao.yu.system.storage;

import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.system.entity.StorageConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

@Slf4j
public class DynamicAliyunOssStorageService implements FileStorageService {

    private final StorageConfig config;
    private Object ossClient;

    public DynamicAliyunOssStorageService(StorageConfig config) {
        this.config = config;
        initClient();
    }

    private void initClient() {
        try {
            Class<?> builderClass = Class.forName("com.aliyun.oss.OSSClientBuilder");
            Object builder = builderClass.getDeclaredConstructor().newInstance();
            var buildMethod = builderClass.getMethod("build", String.class, String.class, String.class);
            ossClient = buildMethod.invoke(builder, config.getEndpoint(), config.getAccessKey(), config.getSecretKey());
        } catch (ClassNotFoundException e) { throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "未找到阿里云 OSS SDK", e); }
        catch (Exception e) { throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "初始化阿里云 OSS 客户端失败", e); }
    }

    @Override public String upload(MultipartFile file, String path) throws Exception { return upload(file.getInputStream(), path, file.getContentType()); }

    @Override
    public String upload(InputStream inputStream, String path, String contentType) throws Exception {
        if (path.startsWith("/")) path = path.substring(1);
        String fullPath = (config.getPathPrefix() != null ? config.getPathPrefix() : "") + path;
        var putMethod = ossClient.getClass().getMethod("putObject", String.class, String.class, InputStream.class);
        putMethod.invoke(ossClient, config.getBucketName(), fullPath, inputStream);
        return getFileUrl(fullPath);
    }

    @Override
    public boolean delete(String fileUrl) {
        try { var m = ossClient.getClass().getMethod("deleteObject", String.class, String.class); m.invoke(ossClient, config.getBucketName(), extractKey(fileUrl)); return true; }
        catch (Exception e) { return false; }
    }

    @Override
    public boolean exists(String fileUrl) {
        try { var m = ossClient.getClass().getMethod("doesObjectExist", String.class, String.class); return (boolean) m.invoke(ossClient, config.getBucketName(), extractKey(fileUrl)); }
        catch (Exception e) { return false; }
    }

    @Override
    public String getFileUrl(String path) {
        if (config.getCustomDomain() != null && !config.getCustomDomain().isEmpty()) {
            String domain = config.getCustomDomain();
            if (!domain.endsWith("/")) domain += "/";
            return domain + path;
        }
        return "https://" + config.getBucketName() + "." + config.getEndpoint() + "/" + path;
    }

    public boolean testConnection() {
        try { ossClient.getClass().getMethod("listBuckets").invoke(ossClient); return true; }
        catch (Exception e) { return false; }
    }

    private String extractKey(String fileUrl) {
        if (fileUrl.startsWith("http")) { int i = fileUrl.indexOf("/", 8); return i > 0 ? fileUrl.substring(i + 1) : fileUrl; }
        return fileUrl;
    }
}
