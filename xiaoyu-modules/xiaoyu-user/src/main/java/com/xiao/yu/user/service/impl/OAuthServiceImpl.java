package com.xiao.yu.user.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.framework.utils.RedisUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.xiao.yu.user.dto.OAuthLoginResult;
import com.xiao.yu.user.dto.OAuthUserInfo;
import com.xiao.yu.user.entity.Role;
import com.xiao.yu.user.entity.ThirdPartyAccount;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.entity.UserRole;
import com.xiao.yu.user.enums.ProviderType;
import com.xiao.yu.user.mapper.RoleMapper;
import com.xiao.yu.user.mapper.ThirdPartyAccountMapper;
import com.xiao.yu.user.mapper.UserRoleMapper;
import com.xiao.yu.common.utils.SafeUrlUtils;
import com.xiao.yu.user.vo.ThirdPartyBindVO;
import com.xiao.yu.user.service.OAuthService;
import com.xiao.yu.user.service.OAuthStrategy;
import com.xiao.yu.user.service.UserService;
import com.xiao.yu.user.config.OAuthProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class OAuthServiceImpl implements OAuthService {

    private static final String STATE_KEY_PREFIX = "oauth:state:";
    private static final long STATE_TTL_SECONDS = 10 * 60;

    private final RedisUtil redisUtil;
    private final UserService userService;
    private final ThirdPartyAccountMapper thirdPartyAccountMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final OAuthProperties oAuthProperties;
    private final List<OAuthStrategy> strategyList;
    private Map<ProviderType, OAuthStrategy> strategyMap;

    public OAuthServiceImpl(RedisUtil redisUtil, UserService userService,
                            ThirdPartyAccountMapper thirdPartyAccountMapper, RoleMapper roleMapper,
                            UserRoleMapper userRoleMapper, OAuthProperties oAuthProperties,
                            List<OAuthStrategy> strategyList) {
        this.redisUtil = redisUtil;
        this.userService = userService;
        this.thirdPartyAccountMapper = thirdPartyAccountMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.oAuthProperties = oAuthProperties;
        this.strategyList = strategyList;
    }

    @PostConstruct
    public void init() {
        strategyMap = strategyList.stream().collect(Collectors.toMap(OAuthStrategy::getProviderType, s -> s));
        log.info("已注册 OAuth 策略: {}", strategyMap.keySet());
    }

    @Override
    public String generateAuthorizeUrl(String provider, Long bindUserId) {
        ProviderType providerType = ProviderType.fromValue(provider);
        OAuthStrategy strategy = getStrategy(providerType);
        String state = UUID.randomUUID().toString().replace("-", "");
        String stateValue = provider + ":" + (bindUserId != null ? bindUserId : "null");
        redisUtil.set(STATE_KEY_PREFIX + state, stateValue, STATE_TTL_SECONDS);
        String redirectUri = getRedirectUri(providerType);
        return strategy.buildAuthorizeUrl(state, redirectUri);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OAuthLoginResult handleCallback(String provider, String code, String state) {
        String stateKey = STATE_KEY_PREFIX + state;
        String stateValue = redisUtil.get(stateKey);
        if (stateValue == null) throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "无效或已过期的 state 参数");
        redisUtil.delete(stateKey);

        String[] parts = stateValue.split(":", 2);
        String storedProvider = parts[0];
        String bindUserIdStr = parts.length > 1 ? parts[1] : "null";
        if (!storedProvider.equals(provider)) throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "state 中的 provider 与回调 provider 不匹配");

        ProviderType providerType = ProviderType.fromValue(provider);
        OAuthStrategy strategy = getStrategy(providerType);
        String redirectUri = getRedirectUri(providerType);
        OAuthUserInfo userInfo = strategy.getUserInfoByCode(code, redirectUri);

        if (!"null".equals(bindUserIdStr)) {
            Long bindUserId = Long.parseLong(bindUserIdStr);
            User user = userService.getById(bindUserId);
            if (user == null) {
                throw new BusinessException(ErrorCode.USER_NOT_FOUND, "绑定目标用户不存在");
            }
            bindToExistingUser(providerType, userInfo, bindUserId);
            return buildLoginResult(user, false);
        } else {
            return findOrCreateUser(providerType, userInfo);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OAuthLoginResult findOrCreateUser(ProviderType providerType, OAuthUserInfo userInfo) {
        ThirdPartyAccount account = thirdPartyAccountMapper.selectOne(
                new LambdaQueryWrapper<ThirdPartyAccount>()
                        .eq(ThirdPartyAccount::getProviderType, providerType.getValue())
                        .eq(ThirdPartyAccount::getProviderUserId, userInfo.getOpenId()));

        if (account != null) {
            User existingUser = userService.getById(account.getUserId());
            if (existingUser == null) throw new BusinessException(ErrorCode.USER_NOT_FOUND, "绑定的用户不存在");
            return buildLoginResult(existingUser, false);
        }

        User newUser = new User();
        newUser.setUsername(providerType.getValue() + "_" + userInfo.getOpenId());
        newUser.setNickname(userInfo.getNickname() != null ? userInfo.getNickname() : "用户");
        // 安全加固：OAuth 用户密码设为 null，防止空密码登录绕过
        newUser.setPassword(null);
        newUser.setAvatarUrl(SafeUrlUtils.normalizeHttpOrRelativeUrl(userInfo.getAvatarUrl()));
        String[] colors = {"bg-blue-500", "bg-green-500", "bg-purple-500", "bg-indigo-500", "bg-pink-500", "bg-yellow-500", "bg-red-500"};
        newUser.setAvatarColor(colors[(int) (Math.random() * colors.length)]);
        userService.save(newUser);

        ThirdPartyAccount newAccount = new ThirdPartyAccount();
        newAccount.setUserId(newUser.getId());
        newAccount.setProviderType(providerType.getValue());
        newAccount.setProviderUserId(userInfo.getOpenId());
        newAccount.setProviderNickname(userInfo.getNickname());
        newAccount.setProviderAvatarUrl(SafeUrlUtils.normalizeHttpOrRelativeUrl(userInfo.getAvatarUrl()));
        thirdPartyAccountMapper.insert(newAccount);

        assignDefaultRole(newUser.getId());
        return buildLoginResult(newUser, true);
    }

    @Override
    public List<ThirdPartyBindVO> getBindList(Long userId) {
        List<ThirdPartyAccount> accounts = thirdPartyAccountMapper.selectList(
                new LambdaQueryWrapper<ThirdPartyAccount>().eq(ThirdPartyAccount::getUserId, userId));
        Map<String, ThirdPartyAccount> boundMap = accounts.stream()
                .collect(Collectors.toMap(ThirdPartyAccount::getProviderType, a -> a, (left, right) -> left));

        List<ThirdPartyBindVO> result = new ArrayList<>();
        for (ProviderType type : ProviderType.values()) {
            ThirdPartyBindVO vo = new ThirdPartyBindVO();
            vo.setProviderType(type.getValue());
            ThirdPartyAccount boundAccount = boundMap.get(type.getValue());
            if (boundAccount != null) {
                vo.setBound(true);
                vo.setProviderNickname(boundAccount.getProviderNickname());
                vo.setProviderAvatarUrl(SafeUrlUtils.normalizeHttpOrRelativeUrl(boundAccount.getProviderAvatarUrl()));
                vo.setBindTime(boundAccount.getCreateTime());
            } else {
                vo.setBound(false);
            }
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbind(Long userId, String provider) {
        ProviderType providerType = ProviderType.fromValue(provider);
        User user = userService.getById(userId);
        if (user == null) throw new BusinessException(ErrorCode.USER_NOT_FOUND);

        // 安全加固：检查密码是否为 null 或空字符串
        boolean hasPassword = user.getPassword() != null && !user.getPassword().isEmpty();
        long bindCount = thirdPartyAccountMapper.selectCount(
                new LambdaQueryWrapper<ThirdPartyAccount>().eq(ThirdPartyAccount::getUserId, userId));
        if (!hasPassword && bindCount <= 1) throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "请先设置密码或绑定其他登录方式");

        ThirdPartyAccount account = thirdPartyAccountMapper.selectOne(
                new LambdaQueryWrapper<ThirdPartyAccount>()
                        .eq(ThirdPartyAccount::getUserId, userId)
                        .eq(ThirdPartyAccount::getProviderType, providerType.getValue()));
        if (account == null) throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "未找到该提供商的绑定记录");
        thirdPartyAccountMapper.deleteById(account.getId());
        log.info("用户 {} 解绑 {} 成功", userId, provider);
    }

    private OAuthStrategy getStrategy(ProviderType providerType) {
        OAuthStrategy strategy = strategyMap.get(providerType);
        if (strategy == null) throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "不支持的登录方式: " + providerType.getValue());
        return strategy;
    }

    private String getRedirectUri(ProviderType providerType) {
        switch (providerType) {
            case QQ: return oAuthProperties.getQq().getRedirectUri();
            case WECHAT: return oAuthProperties.getWechat().getRedirectUri();
            default: throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "该提供商不支持 OAuth 回调: " + providerType.getValue());
        }
    }

    @Override
    public void bindToExistingUser(ProviderType providerType, OAuthUserInfo userInfo, Long userId) {
        ThirdPartyAccount currentBinding = thirdPartyAccountMapper.selectOne(
                new LambdaQueryWrapper<ThirdPartyAccount>()
                        .eq(ThirdPartyAccount::getUserId, userId)
                        .eq(ThirdPartyAccount::getProviderType, providerType.getValue()));
        if (currentBinding != null) {
            if (Objects.equals(currentBinding.getProviderUserId(), userInfo.getOpenId())) {
                return;
            }
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "当前账号已绑定该登录方式，请先解绑后再绑定新账号");
        }

        ThirdPartyAccount existing = thirdPartyAccountMapper.selectOne(
                new LambdaQueryWrapper<ThirdPartyAccount>()
                        .eq(ThirdPartyAccount::getProviderType, providerType.getValue())
                        .eq(ThirdPartyAccount::getProviderUserId, userInfo.getOpenId()));
        if (existing != null) {
            if (existing.getUserId().equals(userId)) return;
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "该第三方账号已绑定其他用户");
        }
        ThirdPartyAccount account = new ThirdPartyAccount();
        account.setUserId(userId);
        account.setProviderType(providerType.getValue());
        account.setProviderUserId(userInfo.getOpenId());
        account.setProviderNickname(userInfo.getNickname());
        account.setProviderAvatarUrl(SafeUrlUtils.normalizeHttpOrRelativeUrl(userInfo.getAvatarUrl()));
        thirdPartyAccountMapper.insert(account);
        log.info("用户 {} 绑定 {} 成功", userId, providerType.getValue());
    }

    private void assignDefaultRole(Long userId) {
        try {
            QueryWrapper<Role> roleWrapper = new QueryWrapper<>();
            roleWrapper.eq("code", "ROLE_USER");
            Role userRole = roleMapper.selectOne(roleWrapper);
            if (userRole != null) {
                UserRole userRoleRelation = new UserRole();
                userRoleRelation.setUserId(userId);
                userRoleRelation.setRoleId(userRole.getId());
                userRoleMapper.insert(userRoleRelation);
                log.info("新用户 {} 已分配默认角色 ROLE_USER", userId);
            } else {
                log.warn("未找到 ROLE_USER 角色，跳过角色分配");
            }
        } catch (Exception e) {
            log.warn("分配默认角色失败: {}", e.getMessage());
        }
    }

    private OAuthLoginResult buildLoginResult(User user, boolean newUser) {
        StpUtil.login(user.getId());
        String token = StpUtil.getTokenValue();
        OAuthLoginResult result = new OAuthLoginResult();
        result.setToken(token);
        result.setUserId(user.getId());
        result.setUsername(user.getUsername());
        result.setNickname(user.getNickname());
        result.setAvatarUrl(SafeUrlUtils.normalizeHttpOrRelativeUrl(user.getAvatarUrl()));
        result.setNewUser(newUser);
        return result;
    }
}
