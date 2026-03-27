package com.xiao.yu.user.service;

import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

/**
 * 公开媒体代理服务。
 * 用于给前台生成短期可用的安全播放地址，避免直接暴露真实视频源地址。
 */
@Slf4j
@Service
public class PublicMediaProxyService {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();
    private static final String DEFAULT_MEDIA_TYPE = "video/mp4";
    private static final int CONNECT_TIMEOUT_MILLIS = 5000;
    private static final int READ_TIMEOUT_MILLIS = 30000;

    @Value("${media.proxy.secret:}")
    private String configuredSecret;

    @Value("${media.proxy.token-ttl-seconds:2592000}")
    private long tokenTtlSeconds;

    @Value("${file.upload.path:uploads}")
    private String uploadPath;

    @Value("${file.upload.url-prefix:/uploads}")
    private String uploadUrlPrefix;

    private String signingSecret;

    @PostConstruct
    public void init() {
        if (StringUtils.hasText(configuredSecret)) {
            signingSecret = configuredSecret.trim();
            return;
        }

        byte[] randomBytes = new byte[32];
        new SecureRandom().nextBytes(randomBytes);
        signingSecret = URL_ENCODER.encodeToString(randomBytes);
        log.warn("media.proxy.secret 未配置，已使用当前进程随机密钥。重启后旧的媒体播放链接会失效，生产环境建议通过 MEDIA_PROXY_SECRET 显式配置。");
    }

    public void maskVideoConfig(java.util.Map<String, String> configMap, String configKey) {
        if (configMap == null || !StringUtils.hasText(configKey)) {
            return;
        }
        String sourceUrl = configMap.get(configKey);
        if (!StringUtils.hasText(sourceUrl)) {
            return;
        }
        configMap.put(configKey, buildSignedVideoUrl(sourceUrl));
    }

    public String buildSignedVideoUrl(String sourceUrl) {
        String normalizedUrl = normalizeSourceUrl(sourceUrl);
        if (!StringUtils.hasText(normalizedUrl)) {
            return "";
        }

        long expiresAt = Instant.now().getEpochSecond() + Math.max(tokenTtlSeconds, 300);
        String encodedUrl = URL_ENCODER.encodeToString(normalizedUrl.getBytes(StandardCharsets.UTF_8));
        String payload = expiresAt + "." + encodedUrl;
        String tokenPayload = URL_ENCODER.encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        String signature = sign(payload);
        return "/api/auth/media/video/" + tokenPayload + "." + signature;
    }

    public ResponseEntity<StreamingResponseBody> streamVideo(String token, String rangeHeader) {
        String sourceUrl = verifyAndExtractSourceUrl(token);
        if (isLocalFileUrl(sourceUrl)) {
            return streamLocalVideo(sourceUrl, rangeHeader);
        }
        return streamRemoteVideo(sourceUrl, rangeHeader);
    }

    private String verifyAndExtractSourceUrl(String token) {
        if (!StringUtils.hasText(token) || !token.contains(".")) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID, "媒体播放链接无效");
        }

        int separatorIndex = token.indexOf('.');
        String payloadToken = token.substring(0, separatorIndex);
        String signature = token.substring(separatorIndex + 1);

        String payload;
        try {
            payload = new String(URL_DECODER.decode(payloadToken), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID, "媒体播放链接无效");
        }

        String expectedSignature = sign(payload);
        if (!MessageDigest.isEqual(signature.getBytes(StandardCharsets.UTF_8), expectedSignature.getBytes(StandardCharsets.UTF_8))) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID, "媒体播放链接校验失败");
        }

        int payloadSeparator = payload.indexOf('.');
        if (payloadSeparator <= 0 || payloadSeparator >= payload.length() - 1) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID, "媒体播放链接无效");
        }

        long expiresAt;
        try {
            expiresAt = Long.parseLong(payload.substring(0, payloadSeparator));
        } catch (NumberFormatException ex) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID, "媒体播放链接无效");
        }

        if (Instant.now().getEpochSecond() > expiresAt) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED, "媒体播放链接已过期");
        }

        try {
            return new String(URL_DECODER.decode(payload.substring(payloadSeparator + 1)), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID, "媒体播放链接无效");
        }
    }

    private ResponseEntity<StreamingResponseBody> streamLocalVideo(String sourceUrl, String rangeHeader) {
        try {
            Path filePath = resolveLocalFilePath(sourceUrl).normalize();
            if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
                throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "视频资源不存在");
            }

            long fileSize = Files.size(filePath);
            String contentType = resolveMediaType(Files.probeContentType(filePath), filePath.getFileName().toString());
            HttpHeaders headers = buildResponseHeaders(contentType);
            headers.set(HttpHeaders.ACCEPT_RANGES, "bytes");

            if (StringUtils.hasText(rangeHeader)) {
                List<HttpRange> ranges = HttpRange.parseRanges(rangeHeader);
                if (ranges.isEmpty()) {
                    return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
                            .headers(headers)
                            .header(HttpHeaders.CONTENT_RANGE, "bytes */" + fileSize)
                            .build();
                }

                HttpRange range = ranges.get(0);
                long start = range.getRangeStart(fileSize);
                long end = range.getRangeEnd(fileSize);
                long contentLength = end - start + 1;

                headers.setContentLength(contentLength);
                headers.set(HttpHeaders.CONTENT_RANGE, "bytes " + start + "-" + end + "/" + fileSize);

                StreamingResponseBody body = outputStream -> {
                    try (InputStream inputStream = Files.newInputStream(filePath)) {
                        inputStream.skipNBytes(start);
                        transferLimited(inputStream, outputStream, contentLength);
                    }
                };

                return new ResponseEntity<>(body, headers, HttpStatus.PARTIAL_CONTENT);
            }

            headers.setContentLength(fileSize);
            StreamingResponseBody body = outputStream -> {
                try (InputStream inputStream = Files.newInputStream(filePath)) {
                    inputStream.transferTo(outputStream);
                }
            };
            return new ResponseEntity<>(body, headers, HttpStatus.OK);
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("本地视频代理失败: {}", sourceUrl, ex);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "视频资源代理失败");
        }
    }

    private ResponseEntity<StreamingResponseBody> streamRemoteVideo(String sourceUrl, String rangeHeader) {
        HttpURLConnection connection = null;
        try {
            URI uri = URI.create(sourceUrl);
            String scheme = uri.getScheme();
            if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                throw new BusinessException(ErrorCode.TOKEN_INVALID, "不支持的媒体源地址");
            }

            connection = (HttpURLConnection) uri.toURL().openConnection();
            connection.setConnectTimeout(CONNECT_TIMEOUT_MILLIS);
            connection.setReadTimeout(READ_TIMEOUT_MILLIS);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestMethod("GET");
            connection.setRequestProperty(HttpHeaders.USER_AGENT, "XiaoYuBlogMediaProxy/1.0");
            connection.setRequestProperty(HttpHeaders.ACCEPT, "video/*,*/*;q=0.8");
            if (StringUtils.hasText(rangeHeader)) {
                connection.setRequestProperty(HttpHeaders.RANGE, rangeHeader);
            }

            int responseCode = connection.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK && responseCode != HttpURLConnection.HTTP_PARTIAL) {
                throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "远程视频资源不可用");
            }

            String contentType = resolveMediaType(connection.getContentType(), uri.getPath());
            HttpHeaders headers = buildResponseHeaders(contentType);
            copyHeaderIfPresent(connection, headers, HttpHeaders.ACCEPT_RANGES);
            copyHeaderIfPresent(connection, headers, HttpHeaders.CONTENT_RANGE);
            copyHeaderIfPresent(connection, headers, HttpHeaders.CONTENT_LENGTH);

            HttpURLConnection finalConnection = connection;
            StreamingResponseBody body = outputStream -> {
                try (InputStream inputStream = finalConnection.getInputStream()) {
                    inputStream.transferTo(outputStream);
                } finally {
                    finalConnection.disconnect();
                }
            };

            return new ResponseEntity<>(body, headers,
                    responseCode == HttpURLConnection.HTTP_PARTIAL ? HttpStatus.PARTIAL_CONTENT : HttpStatus.OK);
        } catch (BusinessException ex) {
            if (connection != null) {
                connection.disconnect();
            }
            throw ex;
        } catch (Exception ex) {
            if (connection != null) {
                connection.disconnect();
            }
            log.error("远程视频代理失败: {}", sourceUrl, ex);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "视频资源代理失败");
        }
    }

    private HttpHeaders buildResponseHeaders(String contentType) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(contentType));
        headers.setCacheControl("private, no-store, max-age=0, must-revalidate");
        headers.setPragma("no-cache");
        headers.setExpires(0);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline");
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("X-Accel-Buffering", "no");
        return headers;
    }

    private void copyHeaderIfPresent(HttpURLConnection connection, HttpHeaders headers, String headerName) {
        String value = connection.getHeaderField(headerName);
        if (StringUtils.hasText(value)) {
            headers.set(headerName, value);
        }
    }

    private boolean isLocalFileUrl(String sourceUrl) {
        String urlPrefix = normalizeUrlPrefix(uploadUrlPrefix);
        if (!StringUtils.hasText(urlPrefix) || !StringUtils.hasText(sourceUrl)) {
            return false;
        }

        String trimmed = sourceUrl.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            try {
                URI uri = URI.create(trimmed);
                return uri.getPath() != null && uri.getPath().startsWith(urlPrefix);
            } catch (Exception ex) {
                return false;
            }
        }

        return trimmed.startsWith(urlPrefix);
    }

    private Path resolveLocalFilePath(String fileUrl) {
        String relativePath = extractRelativePath(fileUrl);
        if (relativePath.startsWith("/")) {
            relativePath = relativePath.substring(1);
        }

        if (Paths.get(uploadPath).isAbsolute()) {
            return Paths.get(uploadPath, relativePath);
        }
        return Paths.get(System.getProperty("user.dir"), uploadPath, relativePath);
    }

    private String extractRelativePath(String fileUrl) {
        if (!StringUtils.hasText(fileUrl)) {
            return "";
        }

        String normalized = fileUrl.trim();
        if (normalized.startsWith("http://") || normalized.startsWith("https://")) {
            int firstPathIndex = normalized.indexOf('/', 8);
            if (firstPathIndex > 0) {
                normalized = normalized.substring(firstPathIndex);
            }
        }

        String urlPrefix = normalizeUrlPrefix(uploadUrlPrefix);
        if (StringUtils.hasText(urlPrefix) && normalized.startsWith(urlPrefix)) {
            normalized = normalized.substring(urlPrefix.length());
        }
        return normalized;
    }

    private String normalizeUrlPrefix(String urlPrefix) {
        if (!StringUtils.hasText(urlPrefix)) {
            return "";
        }

        String normalized = urlPrefix.trim();
        if (!normalized.startsWith("/")) {
            normalized = "/" + normalized;
        }
        if (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private String normalizeSourceUrl(String sourceUrl) {
        return StringUtils.hasText(sourceUrl) ? sourceUrl.trim() : "";
    }

    private String resolveMediaType(String contentType, String path) {
        if (StringUtils.hasText(contentType)) {
            return contentType;
        }

        String lowerPath = path == null ? "" : path.toLowerCase();
        if (lowerPath.endsWith(".webm")) {
            return "video/webm";
        }
        if (lowerPath.endsWith(".ogg") || lowerPath.endsWith(".ogv")) {
            return "video/ogg";
        }
        if (lowerPath.endsWith(".mov")) {
            return "video/quicktime";
        }
        return DEFAULT_MEDIA_TYPE;
    }

    private void transferLimited(InputStream inputStream, java.io.OutputStream outputStream, long bytesToTransfer) throws IOException {
        byte[] buffer = new byte[8192];
        long remaining = bytesToTransfer;
        while (remaining > 0) {
            int maxRead = (int) Math.min(buffer.length, remaining);
            int read = inputStream.read(buffer, 0, maxRead);
            if (read < 0) {
                break;
            }
            outputStream.write(buffer, 0, read);
            remaining -= read;
        }
    }

    private String sign(String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(signingSecret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            return URL_ENCODER.encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "媒体签名生成失败", ex);
        }
    }
}
