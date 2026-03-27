package com.xiao.yu.message.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.service.SysConfigService;
import com.xiao.yu.common.utils.HtmlUtils;
import com.xiao.yu.common.utils.SensitiveWordUtil;
import com.xiao.yu.message.dto.MomentDto;
import com.xiao.yu.message.entity.Moment;
import com.xiao.yu.message.mapper.MomentMapper;
import com.xiao.yu.message.service.MomentService;
import com.xiao.yu.message.support.MomentTableInitializer;
import com.xiao.yu.message.vo.MomentVO;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MomentServiceImpl extends ServiceImpl<MomentMapper, Moment> implements MomentService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 20;
    private static final int STATUS_VISIBLE = 1;
    private static final int MAX_CONTENT_LENGTH = 300;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final UserMapper userMapper;
    private final MomentTableInitializer momentTableInitializer;
    private final SysConfigService sysConfigService;

    @Override
    public Page<MomentVO> getMomentPage(Integer page, Integer pageSize) {
        ensureTableReady();

        long current = page == null || page < 1 ? DEFAULT_PAGE : page;
        long size = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);

        Page<Moment> entityPage = page(
                new Page<>(current, size),
                new LambdaQueryWrapper<Moment>()
                        .eq(Moment::getStatus, STATUS_VISIBLE)
                        .orderByDesc(Moment::getCreateTime)
                        .orderByDesc(Moment::getId));

        List<MomentVO> records = buildMomentVOList(entityPage.getRecords());
        Page<MomentVO> result = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        result.setRecords(records);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MomentVO createMoment(MomentDto dto, Long userId) {
        ensureTableReady();
        String normalizedContent = normalizeContent(dto.getContent());
        if (normalizedContent.isEmpty()) {
            throw new BusinessException("说说内容不能为空");
        }
        if (normalizedContent.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessException("说说内容不能超过" + MAX_CONTENT_LENGTH + "个字符");
        }
        String sensitiveWords = sysConfigService.getConfigValue("security", "sensitiveWords", "");
        boolean autoReplaceSensitiveWords = "true".equals(sysConfigService.getConfigValue("security", "sensitiveWordsAutoReplace", "false"));
        String sensitiveWordsReplaceChar = sysConfigService.getConfigValue("security", "sensitiveWordsReplaceChar", "*");
        String momentContent = autoReplaceSensitiveWords
                ? SensitiveWordUtil.replace(normalizedContent, sensitiveWords, sensitiveWordsReplaceChar)
                : normalizedContent;
        if (!autoReplaceSensitiveWords && SensitiveWordUtil.contains(momentContent, sensitiveWords)) {
            throw new BusinessException("说说内容包含违规词汇");
        }

        Moment moment = new Moment();
        moment.setUserId(userId);
        moment.setContent(HtmlUtils.escapeHtml(momentContent));
        moment.setStatus(STATUS_VISIBLE);
        save(moment);

        Moment saved = getById(moment.getId());
        if (saved == null) {
            throw new BusinessException("说说发布失败，请稍后重试");
        }
        return buildMomentVO(saved, getUserMap(Set.of(userId)).get(userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteMoment(Long momentId, Long userId) {
        ensureTableReady();
        Moment moment = getById(momentId);
        if (moment == null) {
            return false;
        }
        boolean hasPermission = userId != null && userId.equals(moment.getUserId());
        if (!hasPermission) {
            try {
                hasPermission = cn.dev33.satoken.stp.StpUtil.hasRole("ROLE_ADMIN");
            } catch (Exception e) {
                log.error("检查说说删除权限失败", e);
            }
        }
        if (!hasPermission) {
            return false;
        }
        return removeById(momentId);
    }

    private List<MomentVO> buildMomentVOList(List<Moment> moments) {
        if (moments == null || moments.isEmpty()) {
            return List.of();
        }
        Map<Long, User> userMap = getUserMap(moments.stream()
                .map(Moment::getUserId)
                .filter(userId -> userId != null && userId > 0)
                .collect(Collectors.toSet()));
        return moments.stream().map(moment -> buildMomentVO(moment, userMap.get(moment.getUserId()))).toList();
    }

    private Map<Long, User> getUserMap(Set<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(User::getId, user -> user, (left, right) -> left));
    }

    private MomentVO buildMomentVO(Moment moment, User author) {
        MomentVO vo = new MomentVO();
        vo.setId(moment.getId());
        vo.setUserId(moment.getUserId());
        vo.setContent(moment.getContent());
        vo.setStatus(moment.getStatus());
        vo.setAuthor(author != null && author.getNickname() != null ? author.getNickname() : "未知用户");
        vo.setAuthorColor(author != null ? author.getAvatarColor() : null);
        vo.setAuthorAvatarUrl(author != null ? author.getAvatarUrl() : null);
        LocalDateTime createTime = moment.getCreateTime();
        vo.setTimestamp(createTime != null ? createTime.format(TIME_FORMATTER) : "");
        return vo;
    }

    private String normalizeContent(String content) {
        if (content == null) {
            return "";
        }
        return content.replace("\r\n", "\n").trim();
    }

    private void ensureTableReady() {
        momentTableInitializer.ensureInitialized();
    }
}
