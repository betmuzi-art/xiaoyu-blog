package com.xiao.yu.system.service.impl;

import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.system.service.FileSecurityService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@Service
public class FileSecurityServiceImpl implements FileSecurityService {

    private static final List<String> ALLOWED_IMAGE_EXTENSIONS = List.of("jpg", "jpeg", "png", "gif", "webp", "bmp");
    private static final List<String> ALLOWED_FILE_EXTENSIONS = List.of(
            "jpg", "jpeg", "png", "gif", "webp", "bmp", "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "zip", "rar"
    );
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
    private static final byte[] JPEG_MAGIC = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_MAGIC = {(byte) 0x89, 0x50, 0x4E, 0x47};
    private static final byte[] GIF_MAGIC = {0x47, 0x49, 0x46};
    private static final byte[] WEBP_MAGIC = {0x52, 0x49, 0x46, 0x46};

    @Override
    public void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.FILE_EMPTY);
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isEmpty()) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "文件名不能为空");
        }

        String extension = getFileExtension(originalFilename);
        if (!isAllowedFileType(originalFilename)) {
            throw new BusinessException(ErrorCode.FILE_TYPE_NOT_SUPPORTED, "不支持的文件类型: " + extension);
        }
        if (!isFileSizeValid(file.getSize())) {
            throw new BusinessException(ErrorCode.FILE_SIZE_EXCEEDED);
        }
        if (!isValidContentType(file.getContentType(), extension)) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "文件内容类型与扩展名不匹配");
        }
        if (isImageFile(extension)) {
            try {
                if (!validateImageMagicNumber(file, extension)) {
                    throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "文件内容与扩展名不匹配");
                }
            } catch (IOException e) {
                throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "文件验证失败");
            }
        }
    }

    @Override
    public boolean isAllowedFileType(String filename) {
        return ALLOWED_FILE_EXTENSIONS.contains(getFileExtension(filename).toLowerCase());
    }

    @Override
    public boolean isFileSizeValid(long fileSize) {
        return fileSize > 0 && fileSize <= MAX_FILE_SIZE;
    }

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.') + 1);
    }

    private boolean isImageFile(String extension) {
        return ALLOWED_IMAGE_EXTENSIONS.contains(extension.toLowerCase());
    }

    private boolean isValidContentType(String contentType, String extension) {
        if (contentType == null) {
            return false;
        }
        if (isImageFile(extension)) {
            return contentType.startsWith("image/");
        }
        return true;
    }

    private boolean validateImageMagicNumber(MultipartFile file, String extension) throws IOException {
        try (InputStream inputStream = file.getInputStream()) {
            byte[] header = new byte[8];
            if (inputStream.read(header) < 3) {
                return false;
            }
            String lowerExtension = extension.toLowerCase();
            if ("jpg".equals(lowerExtension) || "jpeg".equals(lowerExtension)) {
                return startsWith(header, JPEG_MAGIC);
            }
            if ("png".equals(lowerExtension)) {
                return startsWith(header, PNG_MAGIC);
            }
            if ("gif".equals(lowerExtension)) {
                return startsWith(header, GIF_MAGIC);
            }
            if ("webp".equals(lowerExtension)) {
                return startsWith(header, WEBP_MAGIC);
            }
            return true;
        }
    }

    private boolean startsWith(byte[] data, byte[] magic) {
        if (data.length < magic.length) {
            return false;
        }
        for (int index = 0; index < magic.length; index++) {
            if (data[index] != magic[index]) {
                return false;
            }
        }
        return true;
    }
}
