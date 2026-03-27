package com.xiao.yu.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.admin.dto.response.AdminBarrageVO;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.message.entity.Barrage;
import com.xiao.yu.message.service.BarrageService;
import com.xiao.yu.message.support.BarrageTableInitializer;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 管理端弹幕服务
 * 处理弹幕的查询、状态更新和删除业务逻辑
 */
@Service
@RequiredArgsConstructor
public class AdminBarrageService {

    private static final int STATUS_HIDDEN = 0;
    private static final int STATUS_VISIBLE = 1;
    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    private final BarrageService barrageService;
    private final UserService userService;
    private final BarrageTableInitializer barrageTableInitializer;

    /**
     * 分页查询弹幕列表
     * @param page 页码
     * @param pageSize 每页大小
     * @param keyword 搜索关键词
     * @param status 弹幕状态
     * @return 弹幕分页结果
     */
    public PageResult<AdminBarrageVO> getBarragePage(Integer page, Integer pageSize, String keyword, Integer status) {
        barrageTableInitializer.ensureInitialized();
        validateStatus(status);

        long current = page == null || page < 1 ? DEFAULT_PAGE : page;
        long size = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);

        LambdaQueryWrapper<Barrage> queryWrapper = new LambdaQueryWrapper<Barrage>()
                .like(StringUtils.hasText(keyword), Barrage::getContent, keyword != null ? keyword.trim() : null)
                .eq(status != null, Barrage::getStatus, status)
                .orderByDesc(Barrage::getCreateTime)
                .orderByDesc(Barrage::getId);

        Page<Barrage> data = barrageService.page(new Page<>(current, size), queryWrapper);
        Map<Long, User> userMap = getUserMap(data.getRecords().stream()
                .map(Barrage::getUserId)
                .filter(userId -> userId != null && userId > 0)
                .collect(Collectors.toSet()));

        List<AdminBarrageVO> records = data.getRecords().stream().map(item -> {
            User user = userMap.get(item.getUserId());
            AdminBarrageVO vo = new AdminBarrageVO();
            vo.setId(item.getId());
            vo.setUserId(item.getUserId());
            vo.setContent(item.getContent());
            vo.setStatus(item.getStatus());
            vo.setCreateTime(item.getCreateTime());
            vo.setAuthorName(resolveAuthorName(user, item.getUserId()));
            vo.setAuthorColor(user != null ? user.getAvatarColor() : null);
            vo.setAuthorAvatarUrl(user != null ? user.getAvatarUrl() : null);
            return vo;
        }).toList();

        return PageResult.of(
                records,
                data.getTotal(),
                data.getCurrent(),
                data.getSize(),
                data.getPages(),
                data.hasPrevious(),
                data.hasNext());
    }

    /**
     * 更新弹幕状态
     * @param id 弹幕ID
     * @param status 新状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateBarrageStatus(Long id, Integer status) {
        barrageTableInitializer.ensureInitialized();
        validateStatus(status);

        Barrage barrage = barrageService.getById(id);
        if (barrage == null) {
            throw new BusinessException("弹幕不存在");
        }

        barrage.setStatus(status);
        boolean success = barrageService.updateById(barrage);
        if (!success) {
            throw new BusinessException("弹幕状态更新失败");
        }
    }

    /**
     * 删除弹幕
     * @param id 弹幕ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteBarrage(Long id) {
        barrageTableInitializer.ensureInitialized();
        boolean success = barrageService.removeById(id);
        if (!success) {
            throw new BusinessException("弹幕不存在或已删除");
        }
    }

    private void validateStatus(Integer status) {
        if (status == null) {
            return;
        }
        if (status != STATUS_HIDDEN && status != STATUS_VISIBLE) {
            throw new BusinessException("弹幕状态值无效");
        }
    }

    private Map<Long, User> getUserMap(Set<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        return userService.listByIds(userIds).stream().collect(Collectors.toMap(User::getId, user -> user, (left, right) -> left));
    }

    private String resolveAuthorName(User user, Long userId) {
        if (user == null) {
            return userId == null ? "未知用户" : "用户#" + userId;
        }
        if (StringUtils.hasText(user.getNickname())) {
            return user.getNickname();
        }
        if (StringUtils.hasText(user.getUsername())) {
            return user.getUsername();
        }
        return user.getId() == null ? "未知用户" : "用户#" + user.getId();
    }
}