package com.xiao.yu.user.service;

import com.xiao.yu.user.entity.LoginLog;
import com.xiao.yu.user.mapper.LoginLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class LoginLogService {

    @Autowired
    private LoginLogMapper loginLogMapper;

    public void recordLoginLog(String username, String ip, String userAgent, boolean success, String failReason) {
        LoginLog log = new LoginLog();
        log.setUsername(username);
        log.setIp(ip);
        log.setUserAgent(userAgent);
        log.setSuccess(success);
        log.setFailReason(failReason);
        log.setLoginTime(LocalDateTime.now());
        loginLogMapper.insert(log);
    }
}
