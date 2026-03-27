package com.xiao.yu.system.storage;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

@Slf4j
@Service("localFileStorageService")
public class LocalFileStorageService implements FileStorageService {

    @Value("${file.upload.path:uploads}")
    private String uploadPath;

    @Value("${file.upload.url-prefix:/uploads}")
    private String urlPrefix;

    public void setUploadPath(String uploadPath) { this.uploadPath = uploadPath; }
    public void setUrlPrefix(String urlPrefix) { this.urlPrefix = urlPrefix; }
    public String getUploadPath() { return uploadPath; }
    public String getUrlPrefix() { return urlPrefix; }

    @Override
    public String upload(MultipartFile file, String path) throws Exception {
        return upload(file.getInputStream(), path, file.getContentType());
    }

    @Override
    public String upload(InputStream inputStream, String path, String contentType) throws Exception {
        Path filePath = getAbsolutePath(path);
        Path parentDir = filePath.getParent();
        if (parentDir != null && !Files.exists(parentDir)) Files.createDirectories(parentDir);
        Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
        return getFileUrl(path);
    }

    @Override
    public boolean delete(String fileUrl) {
        try {
            Path filePath = getAbsolutePath(extractRelativePath(fileUrl));
            if (Files.exists(filePath)) { Files.delete(filePath); return true; }
            return false;
        } catch (IOException e) { return false; }
    }

    @Override
    public boolean exists(String fileUrl) {
        try { return Files.exists(getAbsolutePath(extractRelativePath(fileUrl))); }
        catch (Exception e) { return false; }
    }

    @Override
    public String getFileUrl(String path) {
        if (!path.startsWith("/")) path = "/" + path;
        String prefix = urlPrefix.endsWith("/") ? urlPrefix.substring(0, urlPrefix.length() - 1) : urlPrefix;
        return prefix + path;
    }

    public Path resolveFilePathFromUrl(String fileUrl) {
        return getAbsolutePath(extractRelativePath(fileUrl));
    }

    private Path getAbsolutePath(String relativePath) {
        if (relativePath.startsWith("/")) relativePath = relativePath.substring(1);
        return Paths.get(uploadPath).isAbsolute() ? Paths.get(uploadPath, relativePath) :
                Paths.get(System.getProperty("user.dir"), uploadPath, relativePath);
    }

    private String extractRelativePath(String fileUrl) {
        if (fileUrl == null) return "";
        if (fileUrl.startsWith("http")) { int i = fileUrl.indexOf("/", 8); if (i > 0) fileUrl = fileUrl.substring(i); }
        if (fileUrl.startsWith(urlPrefix)) fileUrl = fileUrl.substring(urlPrefix.length());
        return fileUrl;
    }
}
