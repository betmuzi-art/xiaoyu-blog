package com.xiao.yu.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.admin.dto.response.AdminFriendLinkApplicationVO;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.message.entity.FriendLinkApplication;
import com.xiao.yu.message.enums.FriendLinkApplicationStatus;
import com.xiao.yu.message.service.FriendLinkApplicationService;
import com.xiao.yu.message.support.FriendLinkApplicationTableInitializer;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 管理端友链申请服务
 * 处理友链申请的查询、状态更新和删除业务逻辑
 */
@Service
@RequiredArgsConstructor
public class AdminFriendLinkApplicationService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    private final FriendLinkApplicationService friendLinkApplicationService;
    private final FriendLinkApplicationTableInitializer tableInitializer;
    private final UserService userService;
    private final AdminSystemService adminSystemService;

    /**
     * 分页查询友链申请列表
     * @param page 页码
     * @param pageSize 每页大小
     * @param keyword 搜索关键词
     * @param status 申请状态
     * @return 友链申请分页结果
     */
    public PageResult<AdminFriendLinkApplicationVO> getApplicationPage(Integer page, Integer pageSize, String keyword, Integer status) {
        tableInitializer.ensureInitialized();
        validateStatus(status, true);

        long current = page == null || page < 1 ? DEFAULT_PAGE : page;
        long size = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);

        QueryWrapper<FriendLinkApplication> queryWrapper = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String trimmedKeyword = keyword.trim();
            queryWrapper.and(wrapper -> wrapper
                    .like("site_name", trimmedKeyword)
                    .or()
                    .like("site_url", trimmedKeyword)
                    .or()
                    .like("contact_name", trimmedKeyword)
                    .or()
                    .like("contact_email", trimmedKeyword));
        }
        if (status != null) {
            queryWrapper.eq("status", status);
        }
        queryWrapper.orderByAsc("status").orderByDesc("id");

        Page<FriendLinkApplication> result = friendLinkApplicationService.page(new Page<>(current, size), queryWrapper);
        Set<Long> userIds = result.getRecords().stream()
                .flatMap(item -> java.util.stream.Stream.of(item.getUserId(), item.getReviewedBy()))
                .filter(id -> id != null && id > 0)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty()
                ? Map.of()
                : userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, user -> user, (left, right) -> left));

        return PageResult.of(
                result.getRecords().stream().map(item -> toAdminVO(item, userMap)).toList(),
                result.getTotal(),
                result.getCurrent(),
                result.getSize(),
                result.getPages(),
                result.hasPrevious(),
                result.hasNext());
    }

    /**
     * 更新友链申请状态
     * @param id 申请ID
     * @param status 新状态
     * @param adminUserId 管理员用户ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status, Long adminUserId) {
        tableInitializer.ensureInitialized();
        validateStatus(status, false);

        FriendLinkApplication application = friendLinkApplicationService.getById(id);
        if (application == null) {
            throw new BusinessException("友链申请不存在");
        }

        // 拒绝后的申请不能再改变状态
        if (application.getStatus() != null && application.getStatus() == FriendLinkApplicationStatus.REJECTED.getValue()) {
            throw new BusinessException("已拒绝的申请不能修改状态");
        }

        application.setStatus(status);
        if (status == FriendLinkApplicationStatus.PENDING.getValue()) {
            application.setReviewedBy(null);
            application.setReviewedTime(null);
        } else {
            application.setReviewedBy(adminUserId);
            application.setReviewedTime(LocalDateTime.now());
        }

        // 如果状态变为"已通过"，自动导入友链
        if (status == FriendLinkApplicationStatus.APPROVED.getValue()) {
            importFriendLink(application);
            application.setImported(true);
        }

        boolean updated = friendLinkApplicationService.updateById(application);
        if (!updated) {
            throw new BusinessException("友链申请状态更新失败");
        }
    }

    /**
     * 将友链申请导入到友链配置中
     * @param application 友链申请
     */
    private void importFriendLink(FriendLinkApplication application) {
        Map<String, String> configs = adminSystemService.getSysConfig("site");
        String friendLinksJson = configs.getOrDefault("friendLinks", "[]");
        
        List<Map<String, Object>> friendLinks;
        try {
            com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();
            friendLinks = objectMapper.readValue(friendLinksJson, 
                objectMapper.getTypeFactory().constructCollectionType(List.class, Map.class));
        } catch (Exception e) {
            friendLinks = new ArrayList<>();
        }

        // 检查是否已存在相同URL的友链
        String normalizedUrl = normalizeUrl(application.getSiteUrl());
        boolean exists = friendLinks.stream()
            .anyMatch(link -> {
                String linkUrl = link.get("url") != null ? link.get("url").toString() : "";
                return normalizeUrl(linkUrl).equals(normalizedUrl);
            });

        if (!exists) {
            Map<String, Object> newLink = new HashMap<>();
            newLink.put("name", application.getSiteName());
            newLink.put("url", application.getSiteUrl());
            newLink.put("description", application.getSiteDescription());
            newLink.put("avatar", application.getSiteLogo() != null ? application.getSiteLogo() : "");
            newLink.put("category", "友情链接");
            newLink.put("tags", application.getTags() != null ? application.getTags() : "");
            newLink.put("badge", "已通过申请");
            newLink.put("featured", false);
            
            friendLinks.add(0, newLink);
            
            try {
                com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();
                String newFriendLinksJson = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(friendLinks);
                Map<String, String> updateConfigs = new HashMap<>();
                updateConfigs.put("friendLinks", newFriendLinksJson);
                adminSystemService.saveSysConfig("site", updateConfigs);
            } catch (Exception e) {
                throw new BusinessException("导入友链配置失败");
            }
        }
    }

    /**
     * 标准化URL，用于比较
     * @param url 原始URL
     * @return 标准化后的URL
     */
    private String normalizeUrl(String url) {
        if (url == null) {
            return "";
        }
        String normalized = url.trim().toLowerCase();
        if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
            normalized = "https://" + normalized;
        }
        // 移除末尾的斜杠
        if (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    /**
     * 删除友链申请
     * @param id 申请ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        tableInitializer.ensureInitialized();
        boolean removed = friendLinkApplicationService.removeById(id);
        if (!removed) {
            throw new BusinessException("友链申请不存在或已删除");
        }
    }

    /**
     * 转换为管理端视图对象
     * @param item 友链申请
     * @param userMap 用户映射
     * @return 管理端视图对象
     */
    private AdminFriendLinkApplicationVO toAdminVO(FriendLinkApplication item, Map<Long, User> userMap) {
        AdminFriendLinkApplicationVO vo = new AdminFriendLinkApplicationVO();
        vo.setId(item.getId());
        vo.setUserId(item.getUserId());
        vo.setSiteName(item.getSiteName());
        vo.setSiteUrl(item.getSiteUrl());
        vo.setSiteLogo(item.getSiteLogo());
        vo.setSiteDescription(item.getSiteDescription());
        vo.setContactName(item.getContactName());
        vo.setContactEmail(item.getContactEmail());
        vo.setRssUrl(item.getRssUrl());
        vo.setTags(item.getTags());
        vo.setRemark(item.getRemark());
        vo.setStatus(item.getStatus());
        vo.setImported(item.getImported() != null && item.getImported());
        vo.setReviewedTime(item.getReviewedTime());
        vo.setCreateTime(item.getCreateTime());

        User submitter = item.getUserId() == null ? null : userMap.get(item.getUserId());
        vo.setSubmitterName(resolveUserName(submitter, item.getContactName(), "游客申请"));
        vo.setSubmitterAvatarUrl(submitter != null ? submitter.getAvatarUrl() : null);
        vo.setSubmitterColor(submitter != null ? submitter.getAvatarColor() : null);

        User reviewer = item.getReviewedBy() == null ? null : userMap.get(item.getReviewedBy());
        vo.setReviewerName(resolveUserName(reviewer, null, null));
        return vo;
    }

    /**
     * 解析用户名称
     * @param user 用户
     * @param fallback 备选名称
     * @param defaultValue 默认值
     * @return 用户名称
     */
    private String resolveUserName(User user, String fallback, String defaultValue) {
        if (user != null) {
            if (StringUtils.hasText(user.getNickname())) {
                return user.getNickname();
            }
            if (StringUtils.hasText(user.getUsername())) {
                return user.getUsername();
            }
            if (user.getId() != null) {
                return "用户#" + user.getId();
            }
        }
        if (StringUtils.hasText(fallback)) {
            return fallback;
        }
        return defaultValue;
    }

    /**
     * 验证状态值
     * @param status 状态值
     * @param allowNull 是否允许为空
     */
    private void validateStatus(Integer status, boolean allowNull) {
        if (status == null) {
            if (allowNull) {
                return;
            }
            throw new BusinessException("友链申请状态不能为空");
        }
        if (!FriendLinkApplicationStatus.isValid(status)) {
            throw new BusinessException("友链申请状态值无效");
        }
    }
}
