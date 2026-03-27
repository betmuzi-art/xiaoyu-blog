package com.xiao.yu.message.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.service.SysConfigService;
import com.xiao.yu.common.utils.HtmlUtils;
import com.xiao.yu.common.utils.SensitiveWordUtil;
import com.xiao.yu.message.dto.FriendLinkApplicationSubmitDto;
import com.xiao.yu.message.entity.FriendLinkApplication;
import com.xiao.yu.message.enums.FriendLinkApplicationStatus;
import com.xiao.yu.message.mapper.FriendLinkApplicationMapper;
import com.xiao.yu.message.service.FriendLinkApplicationService;
import com.xiao.yu.message.support.FriendLinkApplicationTableInitializer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class FriendLinkApplicationServiceImpl extends ServiceImpl<FriendLinkApplicationMapper, FriendLinkApplication>
        implements FriendLinkApplicationService {

    private final FriendLinkApplicationTableInitializer tableInitializer;
    private final SysConfigService sysConfigService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submitApplication(FriendLinkApplicationSubmitDto dto, Long userId) {
        tableInitializer.ensureInitialized();

        String sensitiveWords = sysConfigService.getConfigValue("security", "sensitiveWords", "");
        boolean autoReplaceSensitiveWords = "true".equals(
                sysConfigService.getConfigValue("security", "sensitiveWordsAutoReplace", "false"));
        String replaceChar = sysConfigService.getConfigValue("security", "sensitiveWordsReplaceChar", "*");

        String siteUrl = normalizeUrl(dto.getSiteUrl(), "站点地址");
        QueryWrapper<FriendLinkApplication> duplicateWrapper = new QueryWrapper<FriendLinkApplication>()
                .eq("site_url", siteUrl)
                .in("status",
                        FriendLinkApplicationStatus.PENDING.getValue(),
                        FriendLinkApplicationStatus.APPROVED.getValue());
        if (count(duplicateWrapper) > 0) {
            throw new BusinessException("该站点已经提交过友链申请，请勿重复提交");
        }

        FriendLinkApplication application = new FriendLinkApplication();
        application.setUserId(userId);
        application.setSiteName(filterText(dto.getSiteName(), "站点名称", 120, true,
                sensitiveWords, autoReplaceSensitiveWords, replaceChar));
        application.setSiteUrl(siteUrl);
        application.setSiteLogo(normalizeOptionalUrl(dto.getSiteLogo(), "Logo 地址"));
        application.setSiteDescription(filterText(dto.getSiteDescription(), "站点简介", 500, true,
                sensitiveWords, autoReplaceSensitiveWords, replaceChar));
        application.setContactName(filterText(dto.getContactName(), "联系人称呼", 80, false,
                sensitiveWords, autoReplaceSensitiveWords, replaceChar));
        application.setContactEmail(normalizeContactInfo(dto.getContactEmail()));
        application.setRssUrl(normalizeOptionalUrl(dto.getRssUrl(), "RSS 地址"));
        application.setTags(normalizeTags(dto.getTags(), sensitiveWords, autoReplaceSensitiveWords, replaceChar));
        application.setRemark(filterText(dto.getRemark(), "补充说明", 500, false,
                sensitiveWords, autoReplaceSensitiveWords, replaceChar));
        application.setStatus(FriendLinkApplicationStatus.PENDING.getValue());

        boolean saved = save(application);
        if (!saved || application.getId() == null) {
            throw new BusinessException("友链申请提交失败，请稍后重试");
        }
        return application.getId();
    }

    private String normalizeContactInfo(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (!StringUtils.hasText(trimmed)) {
            throw new BusinessException("联系方式不能为空");
        }
        if (trimmed.length() > 120) {
            throw new BusinessException("联系方式不能超过120个字符");
        }
        return trimmed;
    }

    private String normalizeOptionalUrl(String value, String fieldName) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return normalizeUrl(value, fieldName);
    }

    private String normalizeUrl(String value, String fieldName) {
        String trimmed = value == null ? "" : value.trim();
        if (!StringUtils.hasText(trimmed)) {
            throw new BusinessException(fieldName + "不能为空");
        }

        String candidate = trimmed.matches("(?i)^https?://.*") ? trimmed : "https://" + trimmed;
        try {
            URI uri = new URI(candidate);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (!StringUtils.hasText(host) || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
                throw new BusinessException(fieldName + "格式不正确");
            }
            return candidate;
        } catch (URISyntaxException ex) {
            throw new BusinessException(fieldName + "格式不正确");
        }
    }

    private String normalizeTags(String value, String sensitiveWords, boolean autoReplaceSensitiveWords, String replaceChar) {
        if (!StringUtils.hasText(value)) {
            return null;
        }

        String[] parts = value.split("[,\\s，]+");
        Set<String> uniqueTags = new LinkedHashSet<>();
        for (String part : parts) {
            String tag = filterText(part, "标签", 20, false, sensitiveWords, autoReplaceSensitiveWords, replaceChar);
            if (StringUtils.hasText(tag)) {
                uniqueTags.add(tag);
            }
            if (uniqueTags.size() >= 8) {
                break;
            }
        }
        return uniqueTags.isEmpty() ? null : String.join(", ", uniqueTags);
    }

    private String filterText(String value,
                              String fieldName,
                              int maxLength,
                              boolean required,
                              String sensitiveWords,
                              boolean autoReplaceSensitiveWords,
                              String replaceChar) {
        String trimmed = value == null ? "" : value.trim();
        if (!StringUtils.hasText(trimmed)) {
            if (required) {
                throw new BusinessException(fieldName + "不能为空");
            }
            return null;
        }
        if (trimmed.length() > maxLength) {
            throw new BusinessException(fieldName + "不能超过" + maxLength + "个字符");
        }

        String escaped = HtmlUtils.escapeHtml(trimmed);
        if (!StringUtils.hasText(escaped) || !StringUtils.hasText(sensitiveWords)) {
            return escaped;
        }

        if (autoReplaceSensitiveWords) {
            return SensitiveWordUtil.replace(escaped, sensitiveWords, replaceChar);
        }
        if (SensitiveWordUtil.contains(escaped, sensitiveWords)) {
            throw new BusinessException(fieldName + "包含违规内容");
        }
        return escaped;
    }
}
