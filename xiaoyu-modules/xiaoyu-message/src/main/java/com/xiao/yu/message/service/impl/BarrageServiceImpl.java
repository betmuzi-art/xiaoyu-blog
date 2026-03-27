package com.xiao.yu.message.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.service.SysConfigService;
import com.xiao.yu.common.utils.HtmlUtils;
import com.xiao.yu.common.utils.SensitiveWordUtil;
import com.xiao.yu.message.dto.BarrageDto;
import com.xiao.yu.message.entity.Barrage;
import com.xiao.yu.message.mapper.BarrageMapper;
import com.xiao.yu.message.service.BarrageService;
import com.xiao.yu.message.support.BarrageTableInitializer;
import com.xiao.yu.message.vo.BarrageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BarrageServiceImpl extends ServiceImpl<BarrageMapper, Barrage> implements BarrageService {

    private static final int DEFAULT_LIMIT = 60;
    private static final int MAX_LIMIT = 120;
    private static final int MAX_CONTENT_LENGTH = 80;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final BarrageTableInitializer barrageTableInitializer;
    private final SysConfigService sysConfigService;

    @Override
    public List<BarrageVO> getLatestBarrages(Integer limit) {
        ensureTableReady();
        int safeLimit = normalizeLimit(limit);
        List<Map<String, Object>> rows = baseMapper.selectLatestWithAuthor(safeLimit);
        if (rows == null || rows.isEmpty()) {
            return new ArrayList<>();
        }
        List<BarrageVO> result = new ArrayList<>(rows.size());
        for (Map<String, Object> row : rows) {
            result.add(convertToVO(row));
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BarrageVO createBarrage(BarrageDto dto, Long userId) {
        ensureTableReady();
        String normalizedContent = normalizeContent(dto.getContent());
        if (normalizedContent.isEmpty()) {
            throw new BusinessException(ErrorCode.MESSAGE_CONTENT_EMPTY, "弹幕内容不能为空");
        }
        if (normalizedContent.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessException(ErrorCode.MESSAGE_CONTENT_TOO_LONG, "弹幕内容不能超过 " + MAX_CONTENT_LENGTH + " 个字符");
        }
        String sensitiveWords = sysConfigService.getConfigValue("security", "sensitiveWords", "");
        boolean autoReplaceSensitiveWords = "true".equals(sysConfigService.getConfigValue("security", "sensitiveWordsAutoReplace", "false"));
        String sensitiveWordsReplaceChar = sysConfigService.getConfigValue("security", "sensitiveWordsReplaceChar", "*");
        String barrageContent = autoReplaceSensitiveWords
                ? SensitiveWordUtil.replace(normalizedContent, sensitiveWords, sensitiveWordsReplaceChar)
                : normalizedContent;
        if (!autoReplaceSensitiveWords && SensitiveWordUtil.contains(barrageContent, sensitiveWords)) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "弹幕内容包含违规词汇");
        }

        Barrage barrage = new Barrage();
        barrage.setUserId(userId);
        barrage.setContent(HtmlUtils.escapeHtml(barrageContent));
        barrage.setStatus(1);
        if (!save(barrage)) {
            throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "弹幕发布失败，请稍后重试");
        }

        Map<String, Object> detail = baseMapper.selectDetailById(barrage.getId());
        if (detail == null || detail.isEmpty()) {
            throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "弹幕发布成功，但读取结果失败");
        }
        return convertToVO(detail);
    }

    private void ensureTableReady() {
        try {
            barrageTableInitializer.ensureInitialized();
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "弹幕表初始化失败，请联系管理员", e);
        }
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null || limit <= 0) {
            return DEFAULT_LIMIT;
        }
        return Math.min(limit, MAX_LIMIT);
    }

    private String normalizeContent(String content) {
        if (content == null) {
            return "";
        }
        return content.replaceAll("\\s+", " ").trim();
    }

    private BarrageVO convertToVO(Map<String, Object> row) {
        BarrageVO vo = new BarrageVO();
        vo.setId(getLong(row.get("id")));
        vo.setUserId(getLong(row.get("user_id")));
        vo.setContent(getString(row.get("content")));
        vo.setAuthor(getString(row.get("author_nickname"), "神秘访客"));
        vo.setAuthorColor(getString(row.get("author_color"), "bg-indigo-500"));
        vo.setAuthorAvatarUrl(getString(row.get("author_avatar_url")));
        vo.setTimestamp(formatTime(row.get("create_time")));
        return vo;
    }

    private Long getLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null) {
            return null;
        }
        return Long.parseLong(String.valueOf(value));
    }

    private String getString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String getString(Object value, String defaultValue) {
        String text = getString(value);
        return text == null || text.isBlank() ? defaultValue : text;
    }

    private String formatTime(Object value) {
        if (value instanceof LocalDateTime localDateTime) {
            return localDateTime.format(TIME_FORMATTER);
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime().format(TIME_FORMATTER);
        }
        if (value == null) {
            return "";
        }
        return String.valueOf(value);
    }
}
