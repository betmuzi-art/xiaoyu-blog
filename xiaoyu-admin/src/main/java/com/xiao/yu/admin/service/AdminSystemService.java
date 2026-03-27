package com.xiao.yu.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.framework.web.PageUtils;
import com.xiao.yu.system.service.SysConfigService;
import com.xiao.yu.user.config.OAuthProperties;
import com.xiao.yu.user.entity.LoginLog;
import com.xiao.yu.user.mapper.LoginLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * 管理端系统设置服务
 * 约定：本层不包装 Result，由 Controller 统一包装成功响应
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminSystemService {

    private final LoginLogMapper loginLogMapper;
    private final SysConfigService sysConfigService;
    private final OAuthProperties oAuthProperties;

    /**
     * 分页查询登录日志，支持关键字与成功状态筛选
     * @param page 页码
     * @param pageSize 每页大小
     * @param keyword 搜索关键词
     * @param success 登录状态
     * @return 登录日志分页结果
     */
    public PageResult<LoginLog> getLoginLogs(Integer page, Integer pageSize,
                                             String keyword, Boolean success) {
        Page<LoginLog> pageParam = new Page<>(page, pageSize);
        LambdaQueryWrapper<LoginLog> wrapper = new LambdaQueryWrapper<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w.like(LoginLog::getUsername, keyword)
                    .or().like(LoginLog::getIp, keyword));
        }
        if (success != null) {
            wrapper.eq(LoginLog::getSuccess, success);
        }
        wrapper.orderByDesc(LoginLog::getLoginTime);

        Page<LoginLog> result = loginLogMapper.selectPage(pageParam, wrapper);
        return PageUtils.toPageResult(result);
    }

    /**
     * 清空登录日志
     */
    @Transactional(rollbackFor = Exception.class)
    public void clearLoginLogs() {
        loginLogMapper.delete(null);
    }

    /**
     * 获取指定分组的系统配置
     * @param group 配置分组
     * @return 配置信息
     */
    public Map<String, String> getSysConfig(String group) {
        return sysConfigService.getGroupConfig(group);
    }

    /**
     * 保存指定分组配置；当分组为 oauth 时同步刷新运行时配置
     * @param group 配置分组
     * @param configs 配置信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveSysConfig(String group, Map<String, String> configs) {
        sysConfigService.saveGroupConfig(group, configs);
        if ("oauth".equals(group)) {
            oAuthProperties.reload();
        }
    }
}
