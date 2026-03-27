package com.xiao.yu.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.admin.dto.response.AdminMomentVO;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.message.entity.Moment;
import com.xiao.yu.message.service.MomentService;
import com.xiao.yu.message.support.MomentTableInitializer;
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
 * 管理端说说服务
 * 处理说说的查询、状态更新和删除业务逻辑
 */
@Service
@RequiredArgsConstructor
public class AdminMomentService {

    private static final int STATUS_HIDDEN = 0;
    private static final int STATUS_VISIBLE = 1;
    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    private final MomentService momentService;
    private final UserService userService;
    private final MomentTableInitializer momentTableInitializer;

    /**
     * 分页查询说说列表
     * @param page 页码
     * @param pageSize 每页大小
     * @param keyword 搜索关键词
     * @param status 说说状态
     * @return 说说分页结果
     */
    public PageResult<AdminMomentVO> getMomentPage(Integer page, Integer pageSize, String keyword, Integer status) {
        momentTableInitializer.ensureInitialized();
        validateStatus(status);

        long current = page == null || page < 1 ? DEFAULT_PAGE : page;
        long size = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);

        LambdaQueryWrapper<Moment> queryWrapper = new LambdaQueryWrapper<Moment>()
                .like(StringUtils.hasText(keyword), Moment::getContent, keyword != null ? keyword.trim() : null)
                .eq(status != null, Moment::getStatus, status)
                .orderByDesc(Moment::getCreateTime)
                .orderByDesc(Moment::getId);

        Page<Moment> data = momentService.page(new Page<>(current, size), queryWrapper);
        Map<Long, User> userMap = getUserMap(data.getRecords().stream()
                .map(Moment::getUserId)
                .filter(userId -> userId != null && userId > 0)
                .collect(Collectors.toSet()));

        List<AdminMomentVO> records = data.getRecords().stream().map(item -> {
            User user = userMap.get(item.getUserId());
            AdminMomentVO vo = new AdminMomentVO();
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
     * 更新说说状态
     * @param id 说说ID
     * @param status 新状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateMomentStatus(Long id, Integer status) {
        momentTableInitializer.ensureInitialized();
        validateStatus(status);

        Moment moment = momentService.getById(id);
        if (moment == null) {
            throw new BusinessException("说说不存在");
        }

        moment.setStatus(status);
        boolean success = momentService.updateById(moment);
        if (!success) {
            throw new BusinessException("说说状态更新失败");
        }
    }

    /**
     * 删除说说
     * @param id 说说ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteMoment(Long id) {
        momentTableInitializer.ensureInitialized();
        boolean success = momentService.removeById(id);
        if (!success) {
            throw new BusinessException("说说不存在或已删除");
        }
    }

    /**
     * 验证状态值
     * @param status 状态值
     */
    private void validateStatus(Integer status) {
        if (status == null) {
            return;
        }
        if (status != STATUS_HIDDEN && status != STATUS_VISIBLE) {
            throw new BusinessException("说说状态值无效");
        }
    }

    /**
     * 获取用户映射
     * @param userIds 用户ID集合
     * @return 用户映射
     */
    private Map<Long, User> getUserMap(Set<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        return userService.listByIds(userIds).stream().collect(Collectors.toMap(User::getId, user -> user, (left, right) -> left));
    }

    /**
     * 解析作者名称
     * @param user 用户
     * @param userId 用户ID
     * @return 作者名称
     */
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
