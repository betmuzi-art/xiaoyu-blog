package com.xiao.yu.system.storage;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.ObjectMetadata;
import com.aliyun.oss.model.PutObjectRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.InputStream;

@Slf4j
@Service("aliyunOssStorageService")
@ConditionalOnClass(name = "com.aliyun.oss.OSS")
@ConditionalOnProperty(name = "file.storage.type", havingValue = "aliyun-oss", matchIfMissing = false)
public class AliyunOssStorageService implements FileStorageService {

    @Value("${file.storage.aliyun.endpoint}") private String endpoint;
    @Value("${file.storage.aliyun.access-key-id}") private String accessKeyId;
    @Value("${file.storage.aliyun.access-key-secret}") private String accessKeySecret;
    @Value("${file.storage.aliyun.bucket-name}") private String bucketName;
    @Value("${file.storage.aliyun.domain:}") private String customDomain;

    private OSS ossClient;

    @PostConstruct
    public void init() {
        if (accessKeyId == null || accessKeyId.isBlank() || accessKeySecret == null || accessKeySecret.isBlank()) {
            log.warn("阿里云OSS凭证未配置（access-key-id/access-key-secret 为空），跳过客户端初始化");
            return;
        }
        try { ossClient = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret); }
        catch (Exception e) { log.error("阿里云OSS客户端初始化失败", e); }
    }

    @PreDestroy
    public void destroy() { if (ossClient != null) ossClient.shutdown(); }

    @Override public String upload(MultipartFile file, String path) throws Exception { return upload(file.getInputStream(), path, file.getContentType()); }

    @Override
    public String upload(InputStream inputStream, String path, String contentType) throws Exception {
        if (ossClient == null) throw new IllegalStateException("阿里云 OSS 客户端未初始化");
        if (path.startsWith("/")) path = path.substring(1);
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentType(contentType);
        ossClient.putObject(new PutObjectRequest(bucketName, path, inputStream, metadata));
        return getFileUrl(path);
    }

    @Override
    public boolean delete(String fileUrl) {
        if (ossClient == null) return false;
        try { String key = extractObjectKey(fileUrl); if (ossClient.doesObjectExist(bucketName, key)) { ossClient.deleteObject(bucketName, key); return true; } return false; }
        catch (Exception e) { return false; }
    }

    @Override
    public boolean exists(String fileUrl) {
        if (ossClient == null) return false;
        try { return ossClient.doesObjectExist(bucketName, extractObjectKey(fileUrl)); }
        catch (Exception e) { return false; }
    }

    @Override
    public String getFileUrl(String path) {
        if (path.startsWith("/")) path = path.substring(1);
        if (customDomain != null && !customDomain.isEmpty()) {
            String domain = customDomain;
            if (!domain.startsWith("http")) domain = "https://" + domain;
            if (domain.endsWith("/")) domain = domain.substring(0, domain.length() - 1);
            return domain + "/" + path;
        }
        return "https://" + bucketName + "." + endpoint + "/" + path;
    }

    private String extractObjectKey(String fileUrl) {
        if (fileUrl.startsWith("http")) { int i = fileUrl.indexOf("/", 8); if (i > 0) fileUrl = fileUrl.substring(i + 1); }
        if (fileUrl.startsWith("/")) fileUrl = fileUrl.substring(1);
        return fileUrl;
    }
}
