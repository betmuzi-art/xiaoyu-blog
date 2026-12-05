SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 表结构：login_log
-- ----------------------------
DROP TABLE IF EXISTS `login_log`;
CREATE TABLE `login_log`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '用户名',
  `ip` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'IP地址',
  `user_agent` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '用户代理',
  `success` tinyint(1) NOT NULL COMMENT '是否成功 1-成功 0-失败',
  `fail_reason` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '失败原因',
  `login_time` datetime NOT NULL COMMENT '登录时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_username`(`username` ASC) USING BTREE,
  INDEX `idx_ip`(`ip` ASC) USING BTREE,
  INDEX `idx_login_time`(`login_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 340 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '登录日志表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：login_log
-- ----------------------------
INSERT INTO `login_log` VALUES (337, 'admin', '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/146.0.0.0 Safari/537.36 Edg/146.0.0.0', 1, NULL, '2026-03-21 12:06:29');
INSERT INTO `login_log` VALUES (338, 'admin', '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/146.0.0.0 Safari/537.36 Edg/146.0.0.0', 1, NULL, '2026-03-21 12:06:38');
INSERT INTO `login_log` VALUES (339, 'admin', '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/146.0.0.0 Safari/537.36 Edg/146.0.0.0', 1, NULL, '2026-03-21 13:19:32');

-- ----------------------------
-- 表结构：sys_config
-- ----------------------------
DROP TABLE IF EXISTS `sys_config`;
CREATE TABLE `sys_config`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `config_group` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '配置分组: site, security, frontend',
  `config_key` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '配置键',
  `config_value` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '配置值',
  `remark` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '配置说明',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_group_key`(`config_group` ASC, `config_key` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 126 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '系统配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：sys_config
-- ----------------------------
INSERT INTO `sys_config` VALUES (1, 'site', 'siteName', '小羽博客', '站点在前台页面、浏览器标题及系统邮件中展示的名称', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (2, 'site', 'siteDescription', '一个温暖的博客社区', '站点简介，用于首页介绍、SEO 描述和分享摘要', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (3, 'site', 'copyright', '', '页脚与部分页面展示的版权声明文案', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (4, 'security', 'maxLoginAttempts', '5', '单个账号连续登录失败达到该次数后将被临时锁定', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (5, 'security', 'lockTime', '30', '账号触发登录失败保护后的锁定时长，单位分钟', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (6, 'security', 'maxIpAttempts', '20', '同一 IP 连续登录失败达到该次数后将被临时限制', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (7, 'security', 'ipLockTime', '60', 'IP 触发登录失败保护后的限制时长，单位分钟', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (8, 'security', 'captchaEnabled', 'true', '登录页是否启用图形验证码校验', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (9, 'security', 'passwordMinLength', '6', '用户注册或修改密码时允许设置的最小密码长度', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (10, 'security', 'registerEnabled', 'true', '是否允许新用户通过前台自行注册账号', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (11, 'security', 'jwtExpiration', '86400000', '登录态 JWT 的有效期，单位毫秒', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (12, 'frontend', 'themeColor', '#1067f5', '前台主题主色，用于按钮、强调色和渐变基调', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (13, 'frontend', 'commentAudit', 'false', '文章评论发布后是否需要管理员审核才可见', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (14, 'frontend', 'articleAudit', 'false', '用户投稿文章发布后是否需要管理员审核才可见', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (15, 'frontend', 'maxCommentLength', '500', '单条评论允许输入的最大字符数', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (16, 'frontend', 'maxMessageLength', '1000', '单条留言允许输入的最大字符数', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (17, 'frontend', 'showOnlineCount', 'true', '前台是否展示当前在线人数统计', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (18, 'frontend', 'enableDarkMode', 'true', '前台是否允许用户切换暗色主题', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (19, 'frontend', 'watermarkEnabled', 'false', '前台页面是否启用全站文字水印', '2026-02-11 23:18:55');
INSERT INTO `sys_config` VALUES (20, 'frontend', 'defaultAvatar', '', '用户未设置头像或头像加载失败时使用的默认头像地址', '2026-02-11 23:20:23');
INSERT INTO `sys_config` VALUES (21, 'frontend', 'watermarkText', '666', '全站水印显示的文字内容，留空时通常回退为站点名称', '2026-02-11 23:20:24');
INSERT INTO `sys_config` VALUES (22, 'site', 'siteLogo', '/uploads/system/c2c246f1-2b43-4b29-a0ea-1f9eab728b8e.png', '站点 Logo 图片地址，用于导航栏、页头等位置', '2026-02-11 23:21:07');
INSERT INTO `sys_config` VALUES (23, 'site', 'siteKeywords', '', '站点 SEO 关键词，通常使用英文逗号分隔', '2026-02-11 23:21:07');
INSERT INTO `sys_config` VALUES (24, 'site', 'icp', '', '站点底部展示的 ICP 备案号', '2026-02-11 23:21:07');
INSERT INTO `sys_config` VALUES (25, 'site', 'announcement', '', '首页或全站公告区域展示的通知文案', '2026-02-11 23:21:07');
INSERT INTO `sys_config` VALUES (26, 'site', 'contactEmail', 'betmuzi@qq.com', '站点对外联系邮箱，用于页脚或联系入口展示', '2026-02-11 23:21:07');
INSERT INTO `sys_config` VALUES (27, 'frontend', 'messageAudit', 'false', '用户留言提交后是否需要管理员审核才可见', '2026-02-12 10:26:06');
INSERT INTO `sys_config` VALUES (28, 'oauth', 'qqEnabled', 'false', '是否启用 QQ 第三方登录入口', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (29, 'oauth', 'qqAppId', '', 'QQ 互联应用的 App ID', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (30, 'oauth', 'qqAppSecret', '', 'QQ 互联应用的 App Secret 敏感凭证', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (31, 'oauth', 'qqRedirectUri', '', 'QQ 登录成功后回调到本站的完整地址', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (32, 'oauth', 'wechatEnabled', 'false', '是否启用微信开放平台网页登录入口', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (33, 'oauth', 'wechatAppId', '', '微信开放平台应用的 App ID', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (34, 'oauth', 'wechatAppSecret', '', '微信开放平台应用的 App Secret 敏感凭证', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (35, 'oauth', 'wechatRedirectUri', '', '微信开放平台登录完成后的回调地址', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (36, 'oauth', 'wechatMpEnabled', 'false', '是否启用微信公众号授权登录入口', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (37, 'oauth', 'wechatMpAppId', '', '微信公众号或服务号的 App ID', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (38, 'oauth', 'wechatMpAppSecret', '', '微信公众号或服务号的 App Secret 敏感凭证', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (39, 'oauth', 'wechatMpToken', '', '微信公众号服务器配置中使用的 Token', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (40, 'oauth', 'emailEnabled', 'false', '是否启用邮箱验证码登录或验证能力', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (41, 'oauth', 'emailHost', '', '发送验证码邮件使用的 SMTP 服务器地址', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (42, 'oauth', 'emailPort', '', 'SMTP 服务端口，如 SSL 常用 465', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (43, 'oauth', 'emailUsername', '', 'SMTP 登录账号，同时也是默认发件邮箱地址', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (44, 'oauth', 'emailPassword', '', 'SMTP 登录密码或邮箱授权码，属于敏感凭证', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (45, 'oauth', 'emailFromName', '', '邮件收件箱中展示的发件人名称', '2026-02-16 21:43:23');
INSERT INTO `sys_config` VALUES (46, 'oauth', 'emailSubject', '', '验证码邮件的默认主题标题', '2026-02-16 22:51:36');
INSERT INTO `sys_config` VALUES (48, 'admin-app', 'requestTimeout', '15000', '管理端接口请求超时时间，单位毫秒', '2026-02-24 11:35:51');
INSERT INTO `sys_config` VALUES (49, 'admin-app', 'cacheTTL', '60000', '管理端请求缓存有效期 TTL，单位毫秒', '2026-02-24 11:35:51');
INSERT INTO `sys_config` VALUES (50, 'admin-app', 'retryDelay', '1000', '管理端接口重试前的等待时间，单位毫秒', '2026-02-24 11:35:51');
INSERT INTO `sys_config` VALUES (51, 'admin-app', 'maxRetry', '2', '管理端请求失败后的最大自动重试次数', '2026-02-24 11:35:51');
INSERT INTO `sys_config` VALUES (52, 'admin-app', 'maxUploadSize', '2097152', '管理端上传文件允许的最大大小，单位字节', '2026-02-24 11:35:51');
INSERT INTO `sys_config` VALUES (53, 'admin-app', 'chatTimeGap', '300000', '聊天记录中插入时间分隔提示的阈值，单位毫秒', '2026-02-24 11:35:51');
INSERT INTO `sys_config` VALUES (54, 'admin-app', 'elementZIndex', '3000', '管理端 Element Plus 弹层组件的基础 z-index', '2026-02-24 11:35:51');
INSERT INTO `sys_config` VALUES (55, 'admin-app', 'pageSizeDefault', '10', '管理端列表默认每页条数', '2026-02-24 11:35:51');
INSERT INTO `sys_config` VALUES (56, 'admin-app', 'pageSizeMedium', '20', '管理端中等密度列表每页条数', '2026-02-24 11:35:51');
INSERT INTO `sys_config` VALUES (57, 'admin-app', 'pageSizeChat', '30', '管理端聊天消息列表每页加载条数', '2026-02-24 11:35:51');
INSERT INTO `sys_config` VALUES (58, 'admin-app', 'defaultSiteName', 'BoardPro', '管理端在未读取到站点配置时使用的默认站点名称', '2026-02-24 11:35:51');
INSERT INTO `sys_config` VALUES (59, 'admin-app', 'maxWalletAmount', '99999', '钱包金额字段默认允许设置的最大值', '2026-02-24 11:35:51');
INSERT INTO `sys_config` VALUES (60, 'frontend', 'messageEnabled', 'true', '前台留言板功能总开关，关闭后隐藏入口并禁止相关操作', '2026-03-09 17:03:13');
INSERT INTO `sys_config` VALUES (61, 'frontend', 'chatEnabled', 'true', '前台即时通讯功能总开关，关闭后隐藏入口并禁止相关操作', '2026-03-09 17:03:13');
INSERT INTO `sys_config` VALUES (66, 'frontend', 'popupAdEnabled', 'true', '前台首页弹窗广告总开关', '2026-03-11 13:16:57');
INSERT INTO `sys_config` VALUES (67, 'frontend', 'popupAdTitle', '测试', '弹窗广告主标题文案', '2026-03-11 13:16:57');
INSERT INTO `sys_config` VALUES (68, 'frontend', 'popupAdContent', '啊啊', '弹窗广告正文说明或活动介绍文案', '2026-03-11 13:16:57');
INSERT INTO `sys_config` VALUES (69, 'frontend', 'popupAdImage', 'https://boardpro.oss-cn-beijing.aliyuncs.com/system/87d8fda4-24a4-4e1e-92a8-c33b1798a82b.jpg', '弹窗广告展示的主视觉图片地址', '2026-03-11 13:16:57');
INSERT INTO `sys_config` VALUES (70, 'frontend', 'popupAdLink', '', '弹窗广告点击跳转的目标链接，留空则不跳转', '2026-03-11 13:16:57');
INSERT INTO `sys_config` VALUES (71, 'frontend', 'popupAdLinkText', '立即查看', '弹窗广告跳转按钮显示的文案', '2026-03-11 13:16:57');
INSERT INTO `sys_config` VALUES (72, 'frontend', 'popupAdDismissHours', '24', '用户关闭弹窗后本地免打扰的持续时长，单位小时', '2026-03-11 13:16:57');
INSERT INTO `sys_config` VALUES (73, 'frontend', 'popupAdBadgeText', '弹窗广告AAA6', '弹窗顶部角标或标签显示的短文案', '2026-03-11 13:57:43');
INSERT INTO `sys_config` VALUES (74, 'frontend', 'popupAdConfirmText', '我知道了', '无跳转场景下弹窗主按钮显示的确认文案', '2026-03-11 13:57:43');
INSERT INTO `sys_config` VALUES (75, 'frontend', 'popupAdCancelText', '稍后再说', '弹窗次按钮或关闭引导按钮显示的文案', '2026-03-11 13:57:43');
INSERT INTO `sys_config` VALUES (76, 'site', 'blogHeroTypingEnabled', 'true', '博客首页导览区标题是否启用打字机动画', '2026-03-14 13:07:43');
INSERT INTO `sys_config` VALUES (77, 'site', 'blogHeroTypingText', '小羽博客', '博客首页导览区打字机动画显示的文字内容', '2026-03-14 13:07:44');
INSERT INTO `sys_config` VALUES (78, 'site', 'globalEffectEnabled', 'true', '前台全局视觉特效总开关', '2026-03-14 14:52:01');
INSERT INTO `sys_config` VALUES (79, 'site', 'globalEffectType', 'sakura', '前台全局视觉特效类型，如樱花、雪花、雨滴等', '2026-03-14 14:52:01');
INSERT INTO `sys_config` VALUES (80, 'site', 'globalEffectOpacity', '0.88', '全局视觉特效图层整体透明度', '2026-03-14 14:52:01');
INSERT INTO `sys_config` VALUES (81, 'site', 'globalEffectZIndex', '9', '全局视觉特效图层的层级 z-index', '2026-03-14 14:52:01');
INSERT INTO `sys_config` VALUES (82, 'site', 'globalEffectSakuraCount', '120', '樱花特效模式下同时渲染的花瓣数量', '2026-03-14 14:52:01');
INSERT INTO `sys_config` VALUES (83, 'site', 'globalEffectSakuraSpeed', '0.5', '樱花特效模式下花瓣下落速度系数', '2026-03-14 14:52:01');
INSERT INTO `sys_config` VALUES (84, 'site', 'globalEffectSakuraWind', '1', '樱花特效模式下花瓣横向飘动强度', '2026-03-14 14:52:01');
INSERT INTO `sys_config` VALUES (85, 'site', 'globalEffectCustomHtml', '', '自定义特效模式注入到页面阴影节点中的 HTML 结构', '2026-03-14 14:52:01');
INSERT INTO `sys_config` VALUES (86, 'site', 'globalEffectCustomCss', '', '自定义特效模式附加到阴影节点中的 CSS 样式', '2026-03-14 14:52:01');
INSERT INTO `sys_config` VALUES (87, 'site', 'globalEffectCustomJs', '', '自定义特效模式执行的 JS 脚本，可返回清理函数', '2026-03-14 14:52:01');
INSERT INTO `sys_config` VALUES (88, 'site', 'globalEffectSnowCount', '250', '雪花特效模式下同时渲染的雪花数量', '2026-03-14 15:02:12');
INSERT INTO `sys_config` VALUES (89, 'site', 'globalEffectSnowSpeed', '1', '雪花特效模式下雪花下落速度系数', '2026-03-14 15:02:12');
INSERT INTO `sys_config` VALUES (90, 'site', 'globalEffectSnowWind', '1', '雪花特效模式下雪花横向飘动强度', '2026-03-14 15:02:12');
INSERT INTO `sys_config` VALUES (91, 'site', 'globalEffectRainCount', '300', '雨滴特效模式下同时渲染的雨滴数量', '2026-03-14 15:07:38');
INSERT INTO `sys_config` VALUES (92, 'site', 'globalEffectRainSpeed', '1', '雨滴特效模式下雨滴下落速度系数', '2026-03-14 15:07:38');
INSERT INTO `sys_config` VALUES (93, 'site', 'globalEffectRainWind', '1', '雨滴特效模式下雨滴倾斜或横向偏移强度', '2026-03-14 15:07:38');
INSERT INTO `sys_config` VALUES (94, 'site', 'globalEffectLeafCount', '80', '落叶特效模式下同时渲染的叶片数量', '2026-03-14 15:17:53');
INSERT INTO `sys_config` VALUES (95, 'site', 'globalEffectLeafSpeed', '1', '落叶特效模式下叶片飘落速度系数', '2026-03-14 15:17:53');
INSERT INTO `sys_config` VALUES (96, 'site', 'globalEffectLeafWind', '1', '落叶特效模式下叶片横向飘动强度', '2026-03-14 15:17:53');
INSERT INTO `sys_config` VALUES (97, 'site', 'globalEffectSmogCount', '40', '雾气特效模式下同时渲染的雾团数量或密度', '2026-03-14 15:23:36');
INSERT INTO `sys_config` VALUES (98, 'site', 'globalEffectSmogSpeed', '1', '雾气特效模式下雾团流动速度系数', '2026-03-14 15:23:36');
INSERT INTO `sys_config` VALUES (99, 'site', 'globalEffectSmogWind', '1', '雾气特效模式下雾团横向漂移强度', '2026-03-14 15:23:36');
INSERT INTO `sys_config` VALUES (100, 'site', 'globalEffectFireflyCount', '180', '萤火虫特效模式下同时渲染的光点数量', '2026-03-14 15:28:13');
INSERT INTO `sys_config` VALUES (101, 'site', 'globalEffectFireflySpeed', '1', '萤火虫特效模式下飞行速度系数', '2026-03-14 15:28:13');
INSERT INTO `sys_config` VALUES (102, 'site', 'globalEffectFireflyWind', '1', '萤火虫特效模式下横向漂移强度', '2026-03-14 15:28:13');
INSERT INTO `sys_config` VALUES (103, 'site', 'globalEffectWarpCount', '800', '星空穿梭特效模式下同时渲染的星点数量', '2026-03-14 15:34:35');
INSERT INTO `sys_config` VALUES (104, 'site', 'globalEffectWarpSpeed', '1', '星空穿梭特效模式下运动速度系数', '2026-03-14 15:34:35');
INSERT INTO `sys_config` VALUES (105, 'site', 'globalEffectWarpWind', '1', '星空穿梭特效模式下横向偏移强度', '2026-03-14 15:34:35');
INSERT INTO `sys_config` VALUES (106, 'site', 'blogHeroBackgroundMode', 'theme', '博客首页导览区背景模式，可选主题渐变、背景图或自定义 CSS', '2026-03-15 21:09:51');
INSERT INTO `sys_config` VALUES (107, 'site', 'blogHeroBackgroundImage', 'https://boardpro.oss-cn-beijing.aliyuncs.com/system/f168e676-887a-4d97-8d1d-9625514df946.png', '导览区背景图模式下使用的图片地址', '2026-03-15 21:09:52');
INSERT INTO `sys_config` VALUES (108, 'site', 'blogHeroBackgroundOverlay', '0.32', '背景图模式下叠加主题色蒙层的透明度', '2026-03-15 21:09:52');
INSERT INTO `sys_config` VALUES (109, 'site', 'blogHeroBackgroundCss', '', '导览区自定义背景模式下直接应用的 CSS 背景值', '2026-03-15 21:09:52');
INSERT INTO `sys_config` VALUES (110, 'frontend', 'galleryBannerKicker', '小羽相册', '相册列表页顶部横幅角标文案', '2026-03-16 16:45:48');
INSERT INTO `sys_config` VALUES (111, 'frontend', 'galleryBannerTitle', '相册', '相册列表页顶部横幅主标题', '2026-03-16 16:45:48');
INSERT INTO `sys_config` VALUES (112, 'frontend', 'galleryBannerDescription', '把旅行、城市、自然与生活片段整理成相册集。', '相册列表页顶部横幅描述文案', '2026-03-16 16:45:48');
INSERT INTO `sys_config` VALUES (113, 'frontend', 'galleryBannerImage', '', '相册列表页顶部横幅使用的封面图片地址', '2026-03-16 16:45:48');
INSERT INTO `sys_config` VALUES (114, 'frontend', 'galleryBannerVideo', '', '相册列表页顶部横幅优先播放的视频地址，留空时回退为图片', '2026-03-16 16:45:48');
INSERT INTO `sys_config` VALUES (115, 'security', 'sensitiveWords', '傻逼\nsb\n草泥马\ncnm\n草你妈\n', '敏感词词库内容，每行一个词条', '2026-03-19 11:07:18');
INSERT INTO `sys_config` VALUES (116, 'security', 'sensitiveWordsAutoReplace', 'true', '命中敏感词后是否自动替换后保存，关闭时直接拦截提交', '2026-03-19 12:10:08');
INSERT INTO `sys_config` VALUES (117, 'security', 'sensitiveWordsReplaceChar', '*', '敏感词自动替换时使用的占位字符，通常为单个符号', '2026-03-19 15:45:03');
INSERT INTO `sys_config` VALUES (118, 'site', 'friendLinks', '[\n  {\n    \"name\": \"小羽博客\",\n    \"url\": \"https://www.yuforum.cn\",\n    \"avatar\": \"https://boardpro.oss-cn-beijing.aliyuncs.com/system/8f801764-af2a-4c4e-80f3-933dec6813fe.png\",\n    \"category\": \"技术博客\",\n    \"tags\": [\n      \"Vue\"\n    ],\n    \"badge\": \"本站\",\n    \"featured\": true\n  }\n]', '前台友链页读取的友链 JSON 数据，包含名称、地址、Logo、标签等信息', '2026-03-19 17:21:19');
INSERT INTO `sys_config` VALUES (119, 'site', 'friendLinkGuideKicker', '申请说明', '友链申请说明模块的角标文案', '2026-03-19 22:05:45');
INSERT INTO `sys_config` VALUES (120, 'site', 'friendLinkGuideTitle', '如何申请互链', '友链申请说明模块的主标题', '2026-03-19 22:05:45');
INSERT INTO `sys_config` VALUES (121, 'site', 'friendLinkGuideSteps', '[\n  {\n    \"title\": \"准备站点信息\",\n    \"description\": \"整理站点名称、访问地址、简介、Logo 与常用标签，申请会更快通过。\"\n  }\n]', '友链申请说明模块的步骤 JSON 列表，包含标题和说明', '2026-03-19 22:05:45');
INSERT INTO `sys_config` VALUES (122, 'site', 'friendLinkRulesKicker', '收录偏好', '友链收录规则模块的角标文案', '2026-03-19 22:05:45');
INSERT INTO `sys_config` VALUES (123, 'site', 'friendLinkRulesTitle', '默认标准', '友链收录规则模块的主标题', '2026-03-19 22:05:45');
INSERT INTO `sys_config` VALUES (124, 'site', 'friendLinkRules', '[\n  \"建议先添加本站信息，再直接在页面表单提交站点名称、地址、简介和 Logo 地址。\"\n]', '友链收录规则内容 JSON 列表，前台按条目展示', '2026-03-19 22:05:45');
INSERT INTO `sys_config` VALUES (125, 'oauth', 'emailTemplate', '', NULL, '2026-03-21 11:33:26');

-- ----------------------------
-- 表数据：sys_config（AI 分组）
-- 说明：以下为 AI 功能默认配置。应用启动时 AiConfigInitializer 也会幂等补齐缺失项，
--      此处预置仅为保证全新库导入后管理端「AI 配置」页面即可见完整字段。
--      默认关闭 AI 总开关，需管理员在后台填写 apiKey 后手动开启。
-- ----------------------------
INSERT INTO `sys_config` VALUES (126, 'ai', 'enabled', 'false', 'AI 功能总开关', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (127, 'ai', 'provider', 'deepseek', '模型供应商标识', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (128, 'ai', 'baseUrl', 'https://api.deepseek.com/v1', 'OpenAI 兼容接口地址', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (129, 'ai', 'apiKey', '', '模型服务密钥，敏感信息', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (130, 'ai', 'model', 'deepseek-chat', '对话模型名称', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (131, 'ai', 'embeddingModel', '', '向量模型名称，留空则 RAG 降级为关键词检索', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (132, 'ai', 'temperature', '0.7', '采样温度，越大越发散', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (133, 'ai', 'maxTokens', '1024', '单次输出 token 上限', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (134, 'ai', 'timeoutSeconds', '60', '请求超时时间，单位秒', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (135, 'ai', 'summaryEnabled', 'true', '文章摘要/关键词/标签生成开关', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (136, 'ai', 'writingAssistEnabled', 'true', 'AI 写作助手开关', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (137, 'ai', 'ragEnabled', 'true', '站内 RAG 问答开关', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (138, 'ai', 'auditEnabled', 'false', '内容 AI 预审开关', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (139, 'ai', 'auditMode', 'advisory', '预审模式：advisory 仅提示，strict 命中即拦截', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (140, 'ai', 'chatCompanionEnabled', 'false', 'AI 聊天伴侣开关', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (141, 'ai', 'chatCompanionName', '小羽', 'AI 聊天伴侣昵称', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (142, 'ai', 'chatCompanionPrompt', '', 'AI 聊天伴侣人设提示词，留空使用内置默认', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (143, 'ai', 'ragTopK', '5', 'RAG 检索返回的片段数', '2026-11-19 18:25:51');
INSERT INTO `sys_config` VALUES (144, 'ai', 'dailyQuotaPerUser', '100', '每用户每日 AI 调用上限，0 表示不限制', '2026-11-19 18:25:51');

-- ----------------------------
-- 表结构：sys_dict
-- ----------------------------
DROP TABLE IF EXISTS `sys_dict`;
CREATE TABLE `sys_dict`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `parent_id` bigint NOT NULL DEFAULT 0 COMMENT '父级ID，0=字典类型（一级），>0=字典数据（二级）',
  `dict_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '编码',
  `dict_label` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '显示名称/标签',
  `dict_value` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '扩展值（JSON 或字符串，可选）',
  `css_class` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '样式类名（可选）',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序',
  `status` tinyint NULL DEFAULT 1 COMMENT '状态：0=停用, 1=启用',
  `remark` varchar(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_parent_id`(`parent_id` ASC) USING BTREE,
  INDEX `idx_dict_code`(`dict_code` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 70 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统字典表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：sys_dict
-- ----------------------------
INSERT INTO `sys_dict` VALUES (1, 0, 'error_code', '错误码', NULL, NULL, 1, 1, '后端错误码到用户友好消息的映射', '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (2, 0, 'tx_type', '交易类型', NULL, NULL, 2, 1, '钱包交易类型：收入、支出、转账、兑换', '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (3, 0, 'tx_source', '交易来源', NULL, NULL, 3, 1, '钱包交易来源：签到、发文、评论等', '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (4, 0, 'storage_type', '存储类型', NULL, NULL, 4, 1, '文件存储方式：本地、阿里云OSS等', '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (5, 0, 'role_display', '角色显示配置', NULL, NULL, 5, 1, '角色在前端的显示名称和样式', '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (6, 1, 'SYS_001', '系统繁忙，请稍后重试', NULL, NULL, 1, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (7, 1, 'SYS_002', '输入信息有误，请检查后重新提交', NULL, NULL, 2, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (8, 1, 'SYS_003', '请求方式不正确', NULL, NULL, 3, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (9, 1, 'SYS_004', '请先登录后再操作', NULL, NULL, 4, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (10, 1, 'SYS_005', '您没有权限执行此操作', NULL, NULL, 5, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (11, 1, 'SYS_006', '操作过于频繁，请稍后再试', NULL, NULL, 6, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (12, 1, 'USER_001', '用户不存在', NULL, NULL, 10, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (13, 1, 'USER_002', '密码错误，请重新输入', NULL, NULL, 11, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (14, 1, 'USER_003', '该用户名已被注册666', NULL, NULL, 12, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 15:51:55');
INSERT INTO `sys_dict` VALUES (15, 1, 'USER_004', '用户已被禁用', NULL, NULL, 13, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (16, 1, 'ARTICLE_001', '文章不存在或已被移除', NULL, NULL, 20, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (17, 1, 'ARTICLE_002', '该文章已被删除', NULL, NULL, 21, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (18, 1, 'COMMENT_001', '评论不存在或已被删除', NULL, NULL, 30, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (19, 1, 'MSG_001', '留言不存在或已被删除', NULL, NULL, 40, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (20, 1, 'FRIEND_001', '好友不存在', NULL, NULL, 50, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (21, 1, 'FRIEND_002', '好友请求已存在', NULL, NULL, 51, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (22, 1, 'FRIEND_003', '好友请求不存在', NULL, NULL, 52, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (23, 1, 'FRIEND_004', '已经是好友关系', NULL, NULL, 53, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (24, 1, 'FRIEND_005', '不能添加自己为好友', NULL, NULL, 54, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (25, 1, 'FRIEND_006', '不是好友关系', NULL, NULL, 55, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (26, 1, 'FRIEND_007', '该好友请求已处理', NULL, NULL, 56, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (27, 1, 'FRIEND_008', '无权处理此好友请求', NULL, NULL, 57, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (28, 1, 'GROUP_001', '群组不存在', NULL, NULL, 60, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (29, 1, 'GROUP_002', '群组已存在', NULL, NULL, 61, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (30, 1, 'GROUP_003', '不是群组成员', NULL, NULL, 62, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (31, 1, 'GROUP_004', '不是群组管理员', NULL, NULL, 63, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (32, 1, 'GROUP_005', '不是群主', NULL, NULL, 64, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (33, 1, 'GROUP_006', '群成员数量已达上限', NULL, NULL, 65, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (34, 1, 'GROUP_007', '不能移除群主', NULL, NULL, 66, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (35, 1, 'GROUP_008', '群主不能直接退出群组', NULL, NULL, 67, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (36, 1, 'GROUP_009', '已经是群成员', NULL, NULL, 68, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (37, 1, 'MESSAGE_001', '消息不存在', NULL, NULL, 70, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (38, 1, 'MESSAGE_002', '消息内容不能为空', NULL, NULL, 71, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (39, 1, 'MESSAGE_003', '消息内容过长', NULL, NULL, 72, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (40, 1, 'MESSAGE_004', '消息发送失败', NULL, NULL, 73, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (41, 1, 'CHAT_001', '聊天会话不存在', NULL, NULL, 80, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (42, 1, 'CHAT_002', '无效的会话类型', NULL, NULL, 81, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (43, 1, 'FILE_001', '文件不能为空', NULL, NULL, 90, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (44, 1, 'FILE_002', '文件大小超过限制', NULL, NULL, 91, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (45, 1, 'FILE_003', '不支持的文件类型', NULL, NULL, 92, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (46, 1, 'FILE_004', '文件上传失败', NULL, NULL, 93, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (47, 1, 'TOKEN_001', 'Token 无效', NULL, NULL, 100, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (48, 1, 'TOKEN_002', 'Token 已过期', NULL, NULL, 101, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (49, 1, 'TOKEN_003', 'Token 已失效', NULL, NULL, 102, 1, NULL, '2026-02-24 11:35:51', '2026-02-24 11:35:51');
INSERT INTO `sys_dict` VALUES (50, 2, 'INCOME', '收入', NULL, NULL, 1, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (51, 2, 'EXPENSE', '支出', NULL, NULL, 2, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (52, 2, 'TRANSFER', '转账', NULL, NULL, 3, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (53, 2, 'EXCHANGE', '兑换', NULL, NULL, 4, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (54, 3, 'CHECK_IN', '签到', NULL, NULL, 1, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (55, 3, 'ARTICLE_PUBLISH', '发文', NULL, NULL, 2, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (56, 3, 'COMMENT', '评论', NULL, NULL, 3, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (57, 3, 'LIKE', '点赞', NULL, NULL, 4, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (58, 3, 'SYSTEM_GIFT', '系统赠送', NULL, NULL, 5, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (59, 3, 'ADMIN_GIFT', '管理员赠送', NULL, NULL, 6, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (60, 3, 'ADMIN_ADJUST', '管理员调整', NULL, NULL, 7, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (61, 3, 'PURCHASE', '购买', NULL, NULL, 8, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (62, 4, 'local', '本地存储', NULL, NULL, 1, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (63, 4, 'aliyun-oss', '阿里云OSS', NULL, NULL, 2, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (64, 4, 'tencent-cos', '腾讯云COS', NULL, NULL, 3, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (65, 4, 'qiniu', '七牛云', NULL, NULL, 4, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (66, 4, 'minio', 'MinIO', NULL, NULL, 5, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (67, 5, 'ROLE_ADMIN', '管理员', '{\"bg\":\"#f3e8ff\",\"color\":\"#9333ea\"}', NULL, 1, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (68, 5, 'ROLE_MODERATOR', '版主', '{\"bg\":\"#dbeafe\",\"color\":\"#2563eb\"}', NULL, 2, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');
INSERT INTO `sys_dict` VALUES (69, 5, 'ROLE_USER', '用户', '{\"bg\":\"#f1f5f9\",\"color\":\"#64748b\"}', NULL, 3, 1, NULL, '2026-02-24 11:41:34', '2026-02-24 11:41:34');

-- ----------------------------
-- 表结构：sys_storage_config
-- ----------------------------
DROP TABLE IF EXISTS `sys_storage_config`;
CREATE TABLE `sys_storage_config`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `storage_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '存储类型: local, aliyun-oss, tencent-cos, qiniu, minio',
  `is_active` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否启用: 0-否, 1-是',
  `endpoint` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '服务地址/Endpoint',
  `access_key` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '访问密钥ID',
  `secret_key` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '访问密钥',
  `bucket_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT 'Bucket名称',
  `custom_domain` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '自定义域名(CDN)',
  `region` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '存储区域',
  `path_prefix` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '路径前缀',
  `local_path` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '本地存储路径',
  `local_url_prefix` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '本地存储URL前缀',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '备注',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '存储配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：sys_storage_config
-- ----------------------------
INSERT INTO `sys_storage_config` VALUES (1, 'local', 1, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 'uploads', '/uploads', '默认本地存储配置', '2026-02-11 22:53:51', '2026-02-11 22:58:15');

-- ----------------------------
-- 表结构：sys_user
-- ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '账号',
  `password` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '加密后的密码',
  `nickname` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '昵称',
  `avatar_color` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'bg-blue-500' COMMENT '头像背景色',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `current_title_id` bigint NULL DEFAULT NULL COMMENT '当前佩戴的称号ID',
  `avatar_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '用户头像图片URL',
  `signature` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '个性签名',
  `experience` int NOT NULL DEFAULT 0 COMMENT '经验值',
  `level` int NOT NULL DEFAULT 1 COMMENT '用户等级',
  `points` int NULL DEFAULT NULL COMMENT '用户积分',
  `user_title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '用户称号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_username`(`username` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 8 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：sys_user
-- ----------------------------
INSERT INTO `sys_user` VALUES (7, 'admin', '$2a$10$oW8hp3Odum4G9dAM0qs.heY/At1mi/5juLm3shykh82wRtwEytB5W', '小羽', 'bg-red-500', '2026-03-21 11:34:16', NULL, '/uploads/system/a8aea175-2607-4f57-a69d-cd63cdb4f8ac.png', NULL, 215, 2, 5, NULL);

-- ----------------------------
-- 表结构：tb_achievement
-- ----------------------------
DROP TABLE IF EXISTS `tb_achievement`;
CREATE TABLE `tb_achievement`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '成就代码（唯一标识）',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '成就名称',
  `description` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '成就描述',
  `icon` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '成就图标CSS样式',
  `color` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'text-yellow-500' COMMENT '称号颜色样式',
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '成就类型：LIKE, MESSAGE, COMMENT',
  `target_count` int NOT NULL COMMENT '目标数量',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序顺序',
  `is_enabled` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_code`(`code` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 13 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '成就定义表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_achievement
-- ----------------------------

-- ----------------------------
-- 表结构：tb_album
-- ----------------------------
DROP TABLE IF EXISTS `tb_album`;
CREATE TABLE `tb_album`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '相册标题',
  `subtitle` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '副标题',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '相册描述',
  `cover_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '封面图',
  `hero_image_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '顶部横幅图片',
  `hero_video_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '顶部横幅视频',
  `is_public` tinyint NOT NULL DEFAULT 1 COMMENT '是否公开: 0-私密, 1-公开',
  `password_protected` tinyint NOT NULL DEFAULT 0 COMMENT '是否启用访问密码',
  `password_hash` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '密码哈希',
  `sort_order` int NOT NULL DEFAULT 0 COMMENT '排序值',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_public_sort_create`(`is_public` ASC, `sort_order` ASC, `create_time` DESC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '相册表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_album
-- ----------------------------

-- ----------------------------
-- 表结构：tb_album_photo
-- ----------------------------
DROP TABLE IF EXISTS `tb_album_photo`;
CREATE TABLE `tb_album_photo`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `album_id` bigint NOT NULL COMMENT '相册ID',
  `image_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '图片地址',
  `title` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '图片标题',
  `category` varchar(60) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '图片分类',
  `location` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '拍摄地点',
  `sort_order` int NOT NULL DEFAULT 0 COMMENT '排序值',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_album_sort_create`(`album_id` ASC, `sort_order` ASC, `create_time` DESC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 17 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '相册图片表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_album_photo
-- ----------------------------

-- ----------------------------
-- 表结构：tb_announcement
-- ----------------------------
DROP TABLE IF EXISTS `tb_announcement`;
CREATE TABLE `tb_announcement`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '公告标题',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '公告内容',
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'INFO' COMMENT '公告类型: INFO-通知, WARNING-警告, SUCCESS-成功',
  `priority` int NOT NULL DEFAULT 0 COMMENT '优先级(数字越大越靠前)',
  `is_published` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否发布: 0-草稿, 1-已发布',
  `start_time` datetime NULL DEFAULT NULL COMMENT '开始显示时间',
  `end_time` datetime NULL DEFAULT NULL COMMENT '结束显示时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_published`(`is_published` ASC) USING BTREE,
  INDEX `idx_priority`(`priority` ASC) USING BTREE,
  INDEX `idx_time_range`(`start_time` ASC, `end_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '公告表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_announcement
-- ----------------------------

-- ----------------------------
-- 表结构：tb_article
-- ----------------------------
DROP TABLE IF EXISTS `tb_article`;
CREATE TABLE `tb_article`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '文章标题',
  `summary` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '文章摘要',
  `content_md` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'Markdown内容',
  `content_html` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT 'HTML内容',
  `cover` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '封面图URL',
  `author_id` bigint NOT NULL COMMENT '作者ID',
  `category_id` bigint NULL DEFAULT NULL COMMENT '分类ID（关联tb_article_category）',
  `views` int NOT NULL DEFAULT 0 COMMENT '浏览量',
  `likes` int NOT NULL DEFAULT 0 COMMENT '点赞数',
  `collections` int NOT NULL DEFAULT 0 COMMENT '收藏数',
  `comments` int NOT NULL DEFAULT 0 COMMENT '评论数',
  `read_time` int NOT NULL DEFAULT 0 COMMENT '预计阅读时长(分钟)',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态: 0-草稿, 1-已发布, 2-已下架',
  `is_top` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否置顶: 0-否, 1-是',
  `is_official` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否官方: 0-否, 1-是',
  `is_featured` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否精选: 0-否, 1-是',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_author_id`(`author_id` ASC) USING BTREE,
  INDEX `idx_category_id`(`category_id` ASC) USING BTREE,
  INDEX `idx_status`(`status` ASC) USING BTREE,
  INDEX `idx_create_time`(`create_time` ASC) USING BTREE,
  INDEX `idx_views`(`views` ASC) USING BTREE,
  INDEX `idx_likes`(`likes` ASC) USING BTREE,
  INDEX `idx_article_status_featured`(`status` ASC, `is_featured` ASC, `create_time` ASC) USING BTREE,
  INDEX `idx_article_category_status`(`category_id` ASC, `status` ASC, `create_time` ASC) USING BTREE,
  INDEX `idx_category_status_featured_time`(`category_id` ASC, `status` ASC, `is_featured` ASC, `create_time` ASC, `views` ASC, `likes` ASC) USING BTREE,
  INDEX `idx_status_category_create_time`(`status` ASC, `category_id` ASC, `create_time` DESC) USING BTREE,
  INDEX `idx_status_likes`(`status` ASC, `likes` DESC) USING BTREE,
  INDEX `idx_status_views`(`status` ASC, `views` DESC) USING BTREE,
  INDEX `idx_author_status_create_time`(`author_id` ASC, `status` ASC, `create_time` DESC) USING BTREE,
  FULLTEXT INDEX `ft_title_summary`(`title`, `summary`)
) ENGINE = InnoDB AUTO_INCREMENT = 10 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_article
-- ----------------------------

-- ----------------------------
-- 表结构：tb_article_category
-- ----------------------------
DROP TABLE IF EXISTS `tb_article_category`;
CREATE TABLE `tb_article_category`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '分类名称',
  `slug` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '分类别名（URL友好）',
  `description` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '分类描述',
  `icon` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'BookOpen' COMMENT '图标名称',
  `color` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'bg-blue-100' COMMENT '分类颜色样式',
  `parent_id` bigint NULL DEFAULT NULL COMMENT '父分类ID（支持二级分类）',
  `sort_order` int NOT NULL DEFAULT 0 COMMENT '排序顺序',
  `article_count` int NOT NULL DEFAULT 0 COMMENT '文章数量（冗余字段）',
  `is_enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用: 0-禁用, 1-启用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_name`(`name` ASC) USING BTREE,
  UNIQUE INDEX `uk_slug`(`slug` ASC) USING BTREE,
  INDEX `idx_parent_id`(`parent_id` ASC) USING BTREE,
  INDEX `idx_sort_order`(`sort_order` ASC) USING BTREE,
  INDEX `idx_enabled`(`is_enabled` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章分类表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_article_category
-- ----------------------------
INSERT INTO `tb_article_category` VALUES (1, '前端开发', 'frontend', '前端技术、框架、工具等', 'Code', 'bg-indigo-100', NULL, 3, 0, 1, '2026-02-08 00:46:50', '2026-03-21 11:17:02');
INSERT INTO `tb_article_category` VALUES (2, '后端开发', 'backend', 'Java、Python、Node.js等后端技术', 'Server', 'bg-green-100', NULL, 0, 0, 1, '2026-02-08 00:46:50', '2026-03-20 17:19:47');
INSERT INTO `tb_article_category` VALUES (3, '数据库', 'database', 'MySQL、Redis、MongoDB等数据库技术', 'Database', 'bg-orange-100', NULL, 3, 0, 1, '2026-02-08 00:46:50', '2026-02-08 00:46:50');

-- ----------------------------
-- 表结构：tb_article_collection
-- ----------------------------
DROP TABLE IF EXISTS `tb_article_collection`;
CREATE TABLE `tb_article_collection`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `article_id` bigint NOT NULL COMMENT '文章ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_article_user`(`article_id` ASC, `user_id` ASC) USING BTREE,
  INDEX `idx_article_id`(`article_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_user_time`(`user_id` ASC, `create_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 13 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章收藏表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_article_collection
-- ----------------------------

-- ----------------------------
-- 表结构：tb_article_comment
-- ----------------------------
DROP TABLE IF EXISTS `tb_article_comment`;
CREATE TABLE `tb_article_comment`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `article_id` bigint NOT NULL COMMENT '文章ID',
  `user_id` bigint NOT NULL COMMENT '评论用户ID',
  `parent_id` bigint NULL DEFAULT NULL COMMENT '父评论ID（支持嵌套回复）',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '评论内容',
  `likes` int NOT NULL DEFAULT 0 COMMENT '点赞数',
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否删除: 0-否, 1-是',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '审核状态: 0-待审核, 1-已通过',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_article_id`(`article_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_parent_id`(`parent_id` ASC) USING BTREE,
  INDEX `idx_create_time`(`create_time` ASC) USING BTREE,
  INDEX `idx_article_deleted_time`(`article_id` ASC, `is_deleted` ASC, `create_time` ASC, `likes` ASC) USING BTREE,
  INDEX `idx_article_create_time`(`article_id` ASC, `create_time` DESC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 27 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章评论表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_article_comment
-- ----------------------------

-- ----------------------------
-- 表结构：tb_article_comment_like
-- ----------------------------
DROP TABLE IF EXISTS `tb_article_comment_like`;
CREATE TABLE `tb_article_comment_like`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `comment_id` bigint NOT NULL COMMENT '评论ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_comment_user`(`comment_id` ASC, `user_id` ASC) USING BTREE,
  INDEX `idx_comment_id`(`comment_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章评论点赞表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_article_comment_like
-- ----------------------------

-- ----------------------------
-- 表结构：tb_article_draft
-- ----------------------------
DROP TABLE IF EXISTS `tb_article_draft`;
CREATE TABLE `tb_article_draft`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '作者ID',
  `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '文章标题',
  `content_md` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT 'Markdown内容',
  `category_id` bigint NULL DEFAULT NULL COMMENT '分类ID',
  `tags` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '标签(JSON数组)',
  `cover` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '封面图',
  `auto_save_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '自动保存时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_auto_save_time`(`auto_save_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章草稿表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_article_draft
-- ----------------------------

-- ----------------------------
-- 表结构：tb_article_like
-- ----------------------------
DROP TABLE IF EXISTS `tb_article_like`;
CREATE TABLE `tb_article_like`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `article_id` bigint NOT NULL COMMENT '文章ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_article_user`(`article_id` ASC, `user_id` ASC) USING BTREE,
  INDEX `idx_article_id`(`article_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_user_time`(`user_id` ASC, `create_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章点赞表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_article_like
-- ----------------------------

-- ----------------------------
-- 表结构：tb_article_tag
-- ----------------------------
DROP TABLE IF EXISTS `tb_article_tag`;
CREATE TABLE `tb_article_tag`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `article_id` bigint NOT NULL COMMENT '文章ID',
  `tag_id` bigint NOT NULL COMMENT '标签ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_article_tag`(`article_id` ASC, `tag_id` ASC) USING BTREE,
  INDEX `idx_article_id`(`article_id` ASC) USING BTREE,
  INDEX `idx_tag_id`(`tag_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 19 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章标签关联表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_article_tag
-- ----------------------------

-- ----------------------------
-- 表结构：tb_article_view_history
-- ----------------------------
DROP TABLE IF EXISTS `tb_article_view_history`;
CREATE TABLE `tb_article_view_history`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `article_id` bigint NOT NULL COMMENT '文章ID',
  `user_id` bigint NULL DEFAULT NULL COMMENT '用户ID (未登录为NULL)',
  `ip_address` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'IP地址',
  `user_agent` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '用户代理',
  `view_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '浏览时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_article_id`(`article_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_view_time`(`view_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '文章浏览历史表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_article_view_history
-- ----------------------------

-- ----------------------------
-- 表结构：tb_barrage
-- ----------------------------
DROP TABLE IF EXISTS `tb_barrage`;
CREATE TABLE `tb_barrage`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '发送用户ID',
  `content` varchar(80) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '弹幕内容',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态: 0-待审核, 1-展示中',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_status_create_time`(`status` ASC, `create_time` DESC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 71 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '独立弹幕表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_barrage
-- ----------------------------
INSERT INTO `tb_barrage` VALUES (70, 7, 'Hello', 1, '2026-03-21 12:39:55');

-- ----------------------------
-- 表结构：tb_category
-- ----------------------------
DROP TABLE IF EXISTS `tb_category`;
CREATE TABLE `tb_category`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '分类名称',
  `color` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'bg-gray-100' COMMENT '分类颜色',
  `icon` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'Collection' COMMENT '图标名称（Element Plus Icons）',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序顺序',
  `is_enabled` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_name`(`name` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '留言分类表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_category
-- ----------------------------
INSERT INTO `tb_category` VALUES (1, '工作', 'bg-blue-100', 'Briefcase', 1, 1, '2026-01-27 10:36:32');
INSERT INTO `tb_category` VALUES (2, '公告', 'bg-red-100', 'Bell', 2, 1, '2026-01-27 10:36:32');
INSERT INTO `tb_category` VALUES (3, '灵感', 'bg-purple-100', 'MagicStick', 3, 1, '2026-01-27 10:36:32');
INSERT INTO `tb_category` VALUES (4, '闲聊', 'bg-yellow-100', 'ChatDotRound', 4, 1, '2026-01-27 10:36:32');

-- ----------------------------
-- 表结构：tb_chat_message
-- ----------------------------
DROP TABLE IF EXISTS `tb_chat_message`;
CREATE TABLE `tb_chat_message`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `sender_id` bigint NOT NULL COMMENT '发送者ID',
  `receiver_id` bigint NOT NULL COMMENT '接收者ID（私聊为用户ID，群聊为群ID）',
  `session_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '会话类型: PRIVATE-私聊, GROUP-群聊',
  `content_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'TEXT' COMMENT '消息类型: TEXT-文本, IMAGE-图片, FILE-文件',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '消息内容',
  `is_read` tinyint NOT NULL DEFAULT 0 COMMENT '是否已读: 0-未读, 1-已读',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '是否删除: 0-未删除, 1-已删除',
  `is_recalled` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否已撤回: 0-未撤回, 1-已撤回',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_sender`(`sender_id` ASC) USING BTREE,
  INDEX `idx_receiver`(`receiver_id` ASC) USING BTREE,
  INDEX `idx_session`(`session_type` ASC, `receiver_id` ASC, `create_time` ASC) USING BTREE,
  INDEX `idx_create_time`(`create_time` ASC) USING BTREE,
  INDEX `idx_chat_msg_private`(`sender_id` ASC, `receiver_id` ASC, `session_type` ASC, `create_time` ASC) USING BTREE,
  INDEX `idx_chat_msg_group`(`receiver_id` ASC, `session_type` ASC, `create_time` ASC) USING BTREE,
  INDEX `idx_chat_msg_unread`(`receiver_id` ASC, `sender_id` ASC, `is_read` ASC, `session_type` ASC) USING BTREE,
  INDEX `idx_chat_msg_id_time`(`id` ASC, `create_time` ASC) USING BTREE,
  INDEX `idx_receiver_read_time`(`receiver_id` ASC, `is_read` ASC, `create_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 711 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '聊天消息表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_chat_message
-- ----------------------------

-- ----------------------------
-- 表结构：tb_chat_session
-- ----------------------------
DROP TABLE IF EXISTS `tb_chat_session`;
CREATE TABLE `tb_chat_session`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `target_id` bigint NOT NULL COMMENT '目标ID（私聊为好友ID，群聊为群ID）',
  `session_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '会话类型: PRIVATE-私聊, GROUP-群聊',
  `last_message_id` bigint NULL DEFAULT NULL COMMENT '最后一条消息ID',
  `last_message_content` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '最后一条消息内容（用于显示）',
  `last_message_time` datetime NULL DEFAULT NULL COMMENT '最后一条消息时间',
  `unread_count` int NOT NULL DEFAULT 0 COMMENT '未读消息数',
  `is_top` tinyint NOT NULL DEFAULT 0 COMMENT '是否置顶: 0-否, 1-是',
  `is_muted` tinyint NOT NULL DEFAULT 0 COMMENT '是否免打扰: 0-否, 1-是',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_target`(`user_id` ASC, `target_id` ASC, `session_type` ASC) USING BTREE,
  INDEX `idx_user`(`user_id` ASC) USING BTREE,
  INDEX `idx_last_time`(`last_message_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 455 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '会话表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_chat_session
-- ----------------------------

-- ----------------------------
-- 表结构：tb_check_in
-- ----------------------------
DROP TABLE IF EXISTS `tb_check_in`;
CREATE TABLE `tb_check_in`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `check_in_date` date NOT NULL COMMENT '签到日期',
  `reward_points` int NULL DEFAULT 5 COMMENT '获得积分',
  `consecutive_days` int NULL DEFAULT 1 COMMENT '连续签到天数',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_date`(`user_id` ASC, `check_in_date` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_check_in_date`(`check_in_date` ASC) USING BTREE,
  INDEX `idx_user_date_consecutive`(`user_id` ASC, `check_in_date` ASC, `consecutive_days` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 30 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '签到记录表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_check_in
-- ----------------------------
INSERT INTO `tb_check_in` VALUES (29, 7, '2026-03-21', 5, 1, '2026-03-21 13:11:30');

-- ----------------------------
-- 表结构：tb_check_in_reward_config
-- ----------------------------
DROP TABLE IF EXISTS `tb_check_in_reward_config`;
CREATE TABLE `tb_check_in_reward_config`  (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '奖励配置名称',
  `currency_id` int NOT NULL COMMENT '货币类型ID',
  `base_amount` decimal(20, 2) NOT NULL COMMENT '基础奖励金额',
  `consecutive_bonus` decimal(20, 2) NULL DEFAULT 0.00 COMMENT '连续签到奖励（每N天）',
  `consecutive_days` int NULL DEFAULT 7 COMMENT '连续天数要求',
  `level_multiplier` json NULL COMMENT '等级倍数配置（JSON格式）',
  `is_default` tinyint(1) NULL DEFAULT 0 COMMENT '是否默认配置',
  `is_active` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_currency_id`(`currency_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '签到奖励配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_check_in_reward_config
-- ----------------------------
INSERT INTO `tb_check_in_reward_config` VALUES (1, '金币签到奖励', 1, 10.00, 20.00, 7, '{\"1\": 1.0, \"2\": 1.2, \"3\": 1.5, \"4\": 2.0, \"5\": 2.5, \"6\": 3.0}', 1, 1, '2026-02-08 18:12:22', '2026-02-08 18:12:22');
INSERT INTO `tb_check_in_reward_config` VALUES (2, '积分签到奖励', 3, 5.00, 10.00, 7, '{\"1\": 1.0, \"2\": 1.1, \"3\": 1.2, \"4\": 1.5, \"5\": 2.0, \"6\": 2.5}', 1, 1, '2026-02-08 18:12:22', '2026-02-08 18:12:22');

-- ----------------------------
-- 表结构：tb_column_article_rel
-- ----------------------------
DROP TABLE IF EXISTS `tb_column_article_rel`;
CREATE TABLE `tb_column_article_rel`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `column_id` bigint NOT NULL COMMENT '专栏ID',
  `article_id` bigint NOT NULL COMMENT '文章ID',
  `sort` int NOT NULL DEFAULT 0 COMMENT '排序',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_column_article`(`column_id` ASC, `article_id` ASC) USING BTREE,
  INDEX `idx_column_id`(`column_id` ASC) USING BTREE,
  INDEX `idx_article_id`(`article_id` ASC) USING BTREE,
  INDEX `idx_column_sort`(`column_id` ASC, `sort` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '专栏文章关联表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_column_article_rel
-- ----------------------------

-- ----------------------------
-- 表结构：tb_column_stats
-- ----------------------------
DROP TABLE IF EXISTS `tb_column_stats`;
CREATE TABLE `tb_column_stats`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `column_id` bigint NOT NULL COMMENT '专栏ID',
  `article_count` int NOT NULL DEFAULT 0 COMMENT '文章数量',
  `subscriber_count` int NOT NULL DEFAULT 0 COMMENT '订阅人数',
  `view_count` int NOT NULL DEFAULT 0 COMMENT '总浏览量',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_column_id`(`column_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 16 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '专栏统计表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_column_stats
-- ----------------------------

-- ----------------------------
-- 表结构：tb_column_subscription
-- ----------------------------
DROP TABLE IF EXISTS `tb_column_subscription`;
CREATE TABLE `tb_column_subscription`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `column_id` bigint NOT NULL COMMENT '专栏ID',
  `user_id` bigint NOT NULL COMMENT '订阅用户ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '订阅时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_column_user`(`column_id` ASC, `user_id` ASC) USING BTREE,
  INDEX `idx_column_id`(`column_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 14 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '专栏订阅表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_column_subscription
-- ----------------------------

-- ----------------------------
-- 表结构：tb_comment
-- ----------------------------
DROP TABLE IF EXISTS `tb_comment`;
CREATE TABLE `tb_comment`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `message_id` bigint NOT NULL COMMENT '所属留言ID',
  `user_id` bigint NOT NULL COMMENT '评论者ID',
  `content` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '审核状态: 0-待审核, 1-已通过',
  `quote_content` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '引用的内容(冗余存储)',
  `quote_author` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '被引用作者(冗余存储)',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_message_id`(`message_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_create_time`(`create_time` ASC) USING BTREE,
  INDEX `idx_message_user_time`(`message_id` ASC, `user_id` ASC, `create_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 215 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '评论表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_comment
-- ----------------------------

-- ----------------------------
-- 表结构：tb_content_version
-- ----------------------------
DROP TABLE IF EXISTS `tb_content_version`;
CREATE TABLE `tb_content_version`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `content_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '内容类型: ARTICLE, MESSAGE',
  `content_id` bigint NOT NULL COMMENT '关联内容 ID',
  `version_number` int NOT NULL COMMENT '版本号',
  `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '标题（文章适用）',
  `content_md` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT 'Markdown 内容',
  `content_html` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT 'HTML 内容（文章适用）',
  `editor_id` bigint NOT NULL COMMENT '编辑者 ID',
  `edit_reason` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '编辑原因',
  `is_rollback` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否回滚操作',
  `rollback_from_version` int NULL DEFAULT NULL COMMENT '回滚目标版本号',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_content_version`(`content_type` ASC, `content_id` ASC, `version_number` ASC) USING BTREE,
  INDEX `idx_content_lookup`(`content_type` ASC, `content_id` ASC, `create_time` DESC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 27 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '内容版本历史表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_content_version
-- ----------------------------

-- ----------------------------
-- 表结构：tb_currency_type
-- ----------------------------
DROP TABLE IF EXISTS `tb_currency_type`;
CREATE TABLE `tb_currency_type`  (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '货币类型ID',
  `code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '货币代码（唯一标识）',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '货币名称',
  `icon` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '货币图标（emoji或图片URL）',
  `color` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '货币颜色',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '货币描述',
  `initial_amount` decimal(20, 2) NULL DEFAULT 0.00 COMMENT '初始金额',
  `max_amount` decimal(20, 2) NULL DEFAULT NULL COMMENT '最大持有量（NULL表示无限制）',
  `can_trade` tinyint(1) NULL DEFAULT 1 COMMENT '是否可交易',
  `can_withdraw` tinyint(1) NULL DEFAULT 0 COMMENT '是否可提现',
  `exchange_rate` decimal(10, 4) NULL DEFAULT 1.0000 COMMENT '兑换比率（相对于基础货币）',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序',
  `is_active` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_code`(`code` ASC) USING BTREE,
  INDEX `idx_sort_order`(`sort_order` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '货币类型配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_currency_type
-- ----------------------------

-- ----------------------------
-- 表结构：tb_friend
-- ----------------------------
DROP TABLE IF EXISTS `tb_friend`;
CREATE TABLE `tb_friend`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `friend_id` bigint NOT NULL COMMENT '好友ID',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态: 0-申请中, 1-已好友, 2-已拉黑',
  `remark` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '好友备注',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_friend`(`user_id` ASC, `friend_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_friend_id`(`friend_id` ASC) USING BTREE,
  INDEX `idx_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 13 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '好友关系表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_friend
-- ----------------------------

-- ----------------------------
-- 表结构：tb_friend_link_application
-- ----------------------------
DROP TABLE IF EXISTS `tb_friend_link_application`;
CREATE TABLE `tb_friend_link_application`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NULL DEFAULT NULL COMMENT '提交用户ID',
  `site_name` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '站点名称',
  `site_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '站点地址',
  `site_logo` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '站点Logo',
  `site_description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '站点简介',
  `contact_name` varchar(80) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系人称呼',
  `contact_email` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '联系邮箱',
  `rss_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'RSS 地址',
  `tags` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '标签',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '补充说明',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态: 0-待处理, 1-已通过, 2-已拒绝',
  `reviewed_by` bigint NULL DEFAULT NULL COMMENT '处理人ID',
  `reviewed_time` datetime NULL DEFAULT NULL COMMENT '处理时间',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `imported` tinyint(1) NULL DEFAULT 0 COMMENT '是否已导入友链列表: 0-否, 1-是',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_status_create_time`(`status` ASC, `create_time` DESC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_site_url`(`site_url`(191) ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '友链申请表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_friend_link_application
-- ----------------------------

-- ----------------------------
-- 表结构：tb_friend_request
-- ----------------------------
DROP TABLE IF EXISTS `tb_friend_request`;
CREATE TABLE `tb_friend_request`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `from_user_id` bigint NOT NULL COMMENT '申请人ID',
  `to_user_id` bigint NOT NULL COMMENT '接收人ID',
  `message` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '申请留言',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态: 0-待处理, 1-已同意, 2-已拒绝',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_from_user`(`from_user_id` ASC) USING BTREE,
  INDEX `idx_to_user`(`to_user_id` ASC) USING BTREE,
  INDEX `idx_status`(`status` ASC) USING BTREE,
  INDEX `idx_create_time`(`create_time` ASC) USING BTREE,
  INDEX `idx_to_user_status_time`(`to_user_id` ASC, `status` ASC, `create_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 11 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '好友申请表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_friend_request
-- ----------------------------

-- ----------------------------
-- 表结构：tb_group
-- ----------------------------
DROP TABLE IF EXISTS `tb_group`;
CREATE TABLE `tb_group`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '群组名称',
  `owner_id` bigint NOT NULL COMMENT '群主ID',
  `avatar_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '群头像URL',
  `description` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '群组描述',
  `max_members` int NOT NULL DEFAULT 200 COMMENT '最大成员数',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '是否删除: 0-未删除, 1-已删除',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_owner`(`owner_id` ASC) USING BTREE,
  INDEX `idx_create_time`(`create_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '群组表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_group
-- ----------------------------

-- ----------------------------
-- 表结构：tb_group_member
-- ----------------------------
DROP TABLE IF EXISTS `tb_group_member`;
CREATE TABLE `tb_group_member`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `group_id` bigint NOT NULL COMMENT '群组ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MEMBER' COMMENT '角色: OWNER-群主, ADMIN-管理员, MEMBER-普通成员',
  `nickname` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '群昵称',
  `join_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_group_user`(`group_id` ASC, `user_id` ASC) USING BTREE,
  INDEX `idx_group`(`group_id` ASC) USING BTREE,
  INDEX `idx_user`(`user_id` ASC) USING BTREE,
  INDEX `idx_join_time`(`join_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '群成员表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_group_member
-- ----------------------------

-- ----------------------------
-- 表结构：tb_group_message_read
-- ----------------------------
DROP TABLE IF EXISTS `tb_group_message_read`;
CREATE TABLE `tb_group_message_read`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `message_id` bigint NOT NULL COMMENT '消息ID',
  `group_id` bigint NOT NULL COMMENT '群组ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `read_time` datetime NOT NULL COMMENT '已读时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_message_user`(`message_id` ASC, `user_id` ASC) USING BTREE,
  INDEX `idx_message_id`(`message_id` ASC) USING BTREE,
  INDEX `idx_group_id`(`group_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 593 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '群聊消息已读状态表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_group_message_read
-- ----------------------------

-- ----------------------------
-- 表结构：tb_hot_ranking
-- ----------------------------
DROP TABLE IF EXISTS `tb_hot_ranking`;
CREATE TABLE `tb_hot_ranking`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `article_id` bigint NOT NULL COMMENT '文章ID',
  `ranking_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '排行类型: DAILY-日榜, WEEKLY-周榜, MONTHLY-月榜',
  `score` decimal(10, 2) NOT NULL DEFAULT 0.00 COMMENT '热度分数',
  `rank_position` int NOT NULL COMMENT '排名位置',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_article_type`(`article_id` ASC, `ranking_type` ASC) USING BTREE,
  INDEX `idx_ranking_type`(`ranking_type` ASC, `rank_position` ASC) USING BTREE,
  INDEX `idx_score`(`score` ASC) USING BTREE,
  INDEX `idx_type_rank_score`(`ranking_type` ASC, `rank_position` ASC, `score` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '热门排行缓存表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_hot_ranking
-- ----------------------------

-- ----------------------------
-- 表结构：tb_message
-- ----------------------------
DROP TABLE IF EXISTS `tb_message`;
CREATE TABLE `tb_message`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '作者ID',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '内容',
  `category_id` bigint NULL DEFAULT NULL COMMENT '分类ID',
  `category` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '闲聊' COMMENT '分类',
  `color` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'bg-yellow-100' COMMENT '卡片颜色',
  `views` int NULL DEFAULT 0 COMMENT '浏览量',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `status` tinyint NULL DEFAULT 1 COMMENT '审核状态: 0-待审核, 1-已通过',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_category_id`(`category_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_category_create_views`(`category_id` ASC, `create_time` ASC, `views` ASC) USING BTREE,
  INDEX `idx_status_create_time`(`status` ASC, `create_time` DESC) USING BTREE,
  INDEX `idx_category_status`(`category_id` ASC, `status` ASC) USING BTREE,
  FULLTEXT INDEX `ft_content`(`content`)
) ENGINE = InnoDB AUTO_INCREMENT = 99 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '留言表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_message
-- ----------------------------

-- ----------------------------
-- 表结构：tb_message_like
-- ----------------------------
DROP TABLE IF EXISTS `tb_message_like`;
CREATE TABLE `tb_message_like`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `message_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_msg_user`(`message_id` ASC, `user_id` ASC) USING BTREE,
  INDEX `idx_message_id`(`message_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 233 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_message_like
-- ----------------------------

-- ----------------------------
-- 表结构：tb_moment
-- ----------------------------
DROP TABLE IF EXISTS `tb_moment`;
CREATE TABLE `tb_moment`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '发布用户ID',
  `content` varchar(300) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '说说内容',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态: 0-隐藏, 1-显示',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_status_create_time`(`status` ASC, `create_time` DESC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 10 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '说说表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_moment
-- ----------------------------
INSERT INTO `tb_moment` VALUES (9, 7, 'Hello', 1, '2026-03-21 12:39:47');

-- ----------------------------
-- 表结构：tb_notification
-- ----------------------------
DROP TABLE IF EXISTS `tb_notification`;
CREATE TABLE `tb_notification`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '接收通知的用户ID',
  `from_user_id` bigint NOT NULL COMMENT '触发通知的用户ID',
  `from_user_nickname` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '触发通知的用户昵称',
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '通知类型：LIKE, COMMENT',
  `message_id` bigint NOT NULL COMMENT '相关的消息ID',
  `message_content` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '消息内容（截取前50字符）',
  `comment_content` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '评论内容（如果是评论通知）',
  `is_read` tinyint(1) NULL DEFAULT 0 COMMENT '是否已读',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_create_time`(`create_time` ASC) USING BTREE,
  INDEX `idx_user_read_time`(`user_id` ASC, `is_read` ASC, `create_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 207 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '通知表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_notification
-- ----------------------------

-- ----------------------------
-- 表结构：tb_permission
-- ----------------------------
DROP TABLE IF EXISTS `tb_permission`;
CREATE TABLE `tb_permission`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '权限ID',
  `code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '权限代码（如 article:publish, message:create）',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '权限名称（如 发布文章）',
  `group_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '权限分组（如 文章管理, 留言管理）',
  `perm_type` tinyint NULL DEFAULT 2 COMMENT '权限类型：0=目录, 1=菜单, 2=按钮/操作',
  `parent_id` bigint NULL DEFAULT 0 COMMENT '父权限ID（0表示顶级）',
  `status` tinyint NULL DEFAULT 1 COMMENT '状态：0=停用, 1=启用',
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '权限描述',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_code`(`code` ASC) USING BTREE,
  INDEX `idx_group`(`group_name` ASC) USING BTREE,
  INDEX `idx_perm_type`(`perm_type` ASC) USING BTREE,
  INDEX `idx_perm_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 33 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '权限定义表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_permission
-- ----------------------------
INSERT INTO `tb_permission` VALUES (1, 'article:publish', '发布文章', '文章管理', 2, 0, 1, '允许用户发布新文章', 1, '2026-02-17 18:40:14');
INSERT INTO `tb_permission` VALUES (2, 'article:edit', '编辑文章', '文章管理', 2, 0, 1, '允许用户编辑自己的文章', 2, '2026-02-17 18:40:14');
INSERT INTO `tb_permission` VALUES (3, 'article:delete', '删除文章', '文章管理', 2, 0, 1, '允许用户删除自己的文章', 3, '2026-02-17 18:40:14');
INSERT INTO `tb_permission` VALUES (4, 'article:comment', '评论文章', '文章管理', 2, 0, 1, '允许用户对文章发表评论', 4, '2026-02-17 18:40:14');
INSERT INTO `tb_permission` VALUES (5, 'message:create', '发布留言', '留言管理', 2, 0, 1, '允许用户在留言板发布留言', 10, '2026-02-17 18:40:14');
INSERT INTO `tb_permission` VALUES (6, 'message:delete', '删除留言', '留言管理', 2, 0, 1, '允许用户删除自己的留言', 11, '2026-02-17 18:40:14');
INSERT INTO `tb_permission` VALUES (7, 'message:comment', '评论留言', '留言管理', 2, 0, 1, '允许用户对留言发表评论', 12, '2026-02-17 18:40:14');
INSERT INTO `tb_permission` VALUES (8, 'chat:send', '发送消息', '社交功能', 2, 0, 1, '允许用户发送聊天消息', 20, '2026-02-17 18:40:14');
INSERT INTO `tb_permission` VALUES (9, 'friend:add', '添加好友', '社交功能', 2, 0, 1, '允许用户发送好友请求', 21, '2026-02-17 18:40:14');
INSERT INTO `tb_permission` VALUES (10, 'group:create', '创建群组', '社交功能', 2, 0, 1, '允许用户创建聊天群组', 22, '2026-02-17 18:40:14');
INSERT INTO `tb_permission` VALUES (11, 'column:create', '创建专栏', '内容管理', 2, 0, 1, '允许用户创建个人专栏', 30, '2026-02-17 18:40:14');
INSERT INTO `tb_permission` VALUES (12, 'file:upload', '上传文件', '内容管理', 2, 0, 1, '允许用户上传图片和文件', 31, '2026-02-17 18:40:14');
INSERT INTO `tb_permission` VALUES (13, 'system:user:list', '用户列表', '系统管理', 2, 0, 1, '查看用户列表', 40, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (14, 'system:user:add', '新增用户', '系统管理', 2, 0, 1, '创建新用户', 41, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (15, 'system:user:edit', '编辑用户', '系统管理', 2, 0, 1, '编辑用户信息', 42, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (16, 'system:user:delete', '删除用户', '系统管理', 2, 0, 1, '删除用户', 43, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (17, 'system:user:role', '分配角色', '系统管理', 2, 0, 1, '为用户分配角色', 44, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (18, 'system:role:list', '角色列表', '系统管理', 2, 0, 1, '查看角色列表', 50, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (19, 'system:role:add', '新增角色', '系统管理', 2, 0, 1, '创建新角色', 51, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (20, 'system:role:edit', '编辑角色', '系统管理', 2, 0, 1, '编辑角色信息', 52, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (21, 'system:role:delete', '删除角色', '系统管理', 2, 0, 1, '删除角色', 53, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (22, 'audit:article:list', '文章审核列表', '内容审核', 2, 0, 1, '查看待审核文章', 60, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (23, 'audit:article:pass', '通过文章', '内容审核', 2, 0, 1, '审核通过文章', 61, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (24, 'audit:article:reject', '拒绝文章', '内容审核', 2, 0, 1, '审核拒绝文章', 62, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (25, 'audit:comment:list', '评论审核列表', '内容审核', 2, 0, 1, '查看待审核评论', 63, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (26, 'audit:comment:pass', '通过评论', '内容审核', 2, 0, 1, '审核通过评论', 64, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (27, 'audit:comment:reject', '拒绝评论', '内容审核', 2, 0, 1, '审核拒绝评论', 65, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (28, 'system:config:view', '查看配置', '系统配置', 2, 0, 1, '查看系统配置', 70, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (29, 'system:config:edit', '修改配置', '系统配置', 2, 0, 1, '修改系统配置', 71, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (30, 'system:log:list', '日志列表', '系统配置', 2, 0, 1, '查看登录日志', 72, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (31, 'system:log:clear', '清空日志', '系统配置', 2, 0, 1, '清空登录日志', 73, '2026-02-17 20:41:09');
INSERT INTO `tb_permission` VALUES (32, 'moment:create', '发布说说', '说说管理', 2, 0, 1, '允许用户发布说说', 13, '2026-03-13 17:17:04');

-- ----------------------------
-- 表结构：tb_personal_column
-- ----------------------------
DROP TABLE IF EXISTS `tb_personal_column`;
CREATE TABLE `tb_personal_column`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '专栏名称',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '专栏描述',
  `cover` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '专栏封面',
  `author_id` bigint NOT NULL COMMENT '作者ID',
  `is_public` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否公开: 0-私有, 1-公开',
  `view_count` int NOT NULL DEFAULT 0 COMMENT '浏览量',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_author_id`(`author_id` ASC) USING BTREE,
  INDEX `idx_is_public`(`is_public` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '个人专栏表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_personal_column
-- ----------------------------

-- ----------------------------
-- 表结构：tb_points_log
-- ----------------------------
DROP TABLE IF EXISTS `tb_points_log`;
CREATE TABLE `tb_points_log`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `points` int NOT NULL COMMENT '积分变动(正数为增加,负数为减少)',
  `type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '变动类型: CHECKIN-签到, PUBLISH-发布文章, LIKE-获赞, COMMENT-评论',
  `description` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '描述',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_type`(`type` ASC) USING BTREE,
  INDEX `idx_create_time`(`create_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '积分变动记录表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_points_log
-- ----------------------------

-- ----------------------------
-- 表结构：tb_role
-- ----------------------------
DROP TABLE IF EXISTS `tb_role`;
CREATE TABLE `tb_role`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色代码（如 ROLE_ADMIN, ROLE_USER）',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色名称（如 管理员, 普通用户）',
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '角色描述',
  `status` tinyint NULL DEFAULT 1 COMMENT '状态：0=停用, 1=启用',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序',
  `data_scope` tinyint NULL DEFAULT 1 COMMENT '数据范围：1=全部, 2=仅本人',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_code`(`code` ASC) USING BTREE,
  INDEX `idx_role_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_role
-- ----------------------------
INSERT INTO `tb_role` VALUES (1, 'ROLE_USER', '普通用户', '系统默认用户角色，拥有基本权限', 1, 0, 1, '2026-01-30 12:08:16');
INSERT INTO `tb_role` VALUES (2, 'ROLE_ADMIN', '管理员', '系统管理员角色，拥有所有权限', 1, 0, 1, '2026-01-30 12:08:16');

-- ----------------------------
-- 表结构：tb_role_permission
-- ----------------------------
DROP TABLE IF EXISTS `tb_role_permission`;
CREATE TABLE `tb_role_permission`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `permission_id` bigint NOT NULL COMMENT '权限ID',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_role_permission`(`role_id` ASC, `permission_id` ASC) USING BTREE,
  INDEX `idx_role_id`(`role_id` ASC) USING BTREE,
  INDEX `idx_permission_id`(`permission_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 428 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色权限关联表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_role_permission
-- ----------------------------
INSERT INTO `tb_role_permission` VALUES (385, 2, 2, '2026-03-05 11:33:15');
INSERT INTO `tb_role_permission` VALUES (386, 2, 3, '2026-03-05 11:33:15');
INSERT INTO `tb_role_permission` VALUES (387, 2, 4, '2026-03-05 11:33:15');
INSERT INTO `tb_role_permission` VALUES (388, 2, 6, '2026-03-05 11:33:15');
INSERT INTO `tb_role_permission` VALUES (389, 2, 7, '2026-03-05 11:33:15');
INSERT INTO `tb_role_permission` VALUES (390, 2, 8, '2026-03-05 11:33:15');
INSERT INTO `tb_role_permission` VALUES (391, 2, 9, '2026-03-05 11:33:15');
INSERT INTO `tb_role_permission` VALUES (392, 2, 10, '2026-03-05 11:33:15');
INSERT INTO `tb_role_permission` VALUES (393, 2, 11, '2026-03-05 11:33:15');
INSERT INTO `tb_role_permission` VALUES (394, 2, 12, '2026-03-05 11:33:15');
INSERT INTO `tb_role_permission` VALUES (395, 2, 13, '2026-03-05 11:33:15');
INSERT INTO `tb_role_permission` VALUES (396, 2, 14, '2026-03-05 11:33:15');
INSERT INTO `tb_role_permission` VALUES (397, 2, 15, '2026-03-05 11:33:15');
INSERT INTO `tb_role_permission` VALUES (398, 2, 16, '2026-03-05 11:33:15');
INSERT INTO `tb_role_permission` VALUES (399, 2, 17, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (400, 2, 18, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (401, 2, 19, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (402, 2, 20, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (403, 2, 21, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (404, 2, 22, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (405, 2, 23, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (406, 2, 24, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (407, 2, 25, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (408, 2, 26, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (409, 2, 27, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (410, 2, 28, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (411, 2, 29, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (412, 2, 30, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (413, 2, 31, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (414, 2, 1, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (415, 2, 5, '2026-03-05 11:33:16');
INSERT INTO `tb_role_permission` VALUES (421, 2, 32, '2026-03-13 17:17:04');
INSERT INTO `tb_role_permission` VALUES (422, 1, 1, '2026-03-21 11:58:01');
INSERT INTO `tb_role_permission` VALUES (423, 1, 5, '2026-03-21 11:58:01');
INSERT INTO `tb_role_permission` VALUES (424, 1, 9, '2026-03-21 11:58:01');
INSERT INTO `tb_role_permission` VALUES (425, 1, 10, '2026-03-21 11:58:01');
INSERT INTO `tb_role_permission` VALUES (426, 1, 32, '2026-03-21 11:58:01');
INSERT INTO `tb_role_permission` VALUES (427, 1, 12, '2026-03-21 11:58:01');

-- ----------------------------
-- 表结构：tb_system_icon
-- ----------------------------
DROP TABLE IF EXISTS `tb_system_icon`;
CREATE TABLE `tb_system_icon`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `icon_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '图标名称',
  `icon_label` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '图标标签',
  `icon_category` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '其他' COMMENT '图标分类',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序',
  `is_enabled` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_icon_name`(`icon_name` ASC) USING BTREE,
  INDEX `idx_category`(`icon_category` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 40 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统图标配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_system_icon
-- ----------------------------
INSERT INTO `tb_system_icon` VALUES (1, 'House', '首页', '常用', 1, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (2, 'HomeFilled', '首页（填充）', '常用', 2, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (3, 'Briefcase', '工作', '常用', 3, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (4, 'Bell', '公告', '常用', 4, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (5, 'MagicStick', '灵感', '常用', 5, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (6, 'ChatDotRound', '闲聊', '常用', 6, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (7, 'Coffee', '咖啡', '常用', 7, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (8, 'Star', '星标', '常用', 8, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (9, 'User', '用户', '常用', 9, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (10, 'Message', '消息', '常用', 10, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (11, 'Monitor', '电脑', '办公', 11, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (12, 'Document', '文档', '办公', 12, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (13, 'Folder', '文件夹', '办公', 13, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (14, 'Edit', '编辑', '办公', 14, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (15, 'Calendar', '日历', '办公', 15, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (16, 'Clock', '时钟', '办公', 16, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (17, 'Notebook', '笔记本', '办公', 17, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (18, 'Reading', '阅读', '办公', 18, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (19, 'Plus', '添加', '操作', 21, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (20, 'Delete', '删除', '操作', 22, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (21, 'Search', '搜索', '操作', 23, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (22, 'Refresh', '刷新', '操作', 24, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (23, 'Download', '下载', '操作', 25, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (24, 'Upload', '上传', '操作', 26, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (25, 'Share', '分享', '操作', 27, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (26, 'TrendCharts', '趋势图', '数据', 31, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (27, 'DataLine', '数据线', '数据', 32, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (28, 'PieChart', '饼图', '数据', 33, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (29, 'Histogram', '柱状图', '数据', 34, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (30, 'Picture', '图片', '媒体', 41, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (31, 'VideoCamera', '视频', '媒体', 42, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (32, 'Headset', '耳机', '媒体', 43, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (33, 'Microphone', '麦克风', '媒体', 44, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (34, 'Trophy', '奖杯', '其他', 51, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (35, 'Medal', '勋章', '其他', 52, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (36, 'Flag', '旗帜', '其他', 53, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (37, 'Lightning', '闪电', '其他', 54, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (38, 'Setting', '设置', '其他', 55, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');
INSERT INTO `tb_system_icon` VALUES (39, 'Tools', '工具', '其他', 56, 1, '2026-02-06 12:04:23', '2026-02-06 12:04:23');

-- ----------------------------
-- 表结构：tb_tag
-- ----------------------------
DROP TABLE IF EXISTS `tb_tag`;
CREATE TABLE `tb_tag`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '标签名称',
  `article_count` int NOT NULL DEFAULT 0 COMMENT '文章引用数',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_name`(`name` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 13 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '标签表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_tag
-- ----------------------------
INSERT INTO `tb_tag` VALUES (3, 'Vue 3', 15, '2026-02-08 17:32:55');
INSERT INTO `tb_tag` VALUES (4, 'React', 12, '2026-02-08 17:32:55');
INSERT INTO `tb_tag` VALUES (5, 'TypeScript', 18, '2026-02-08 17:32:55');
INSERT INTO `tb_tag` VALUES (6, 'JavaScript', 25, '2026-02-08 17:32:55');
INSERT INTO `tb_tag` VALUES (7, 'CSS', 10, '2026-02-08 17:32:55');
INSERT INTO `tb_tag` VALUES (8, 'HTML', 8, '2026-02-08 17:32:55');
INSERT INTO `tb_tag` VALUES (9, 'Webpack', 6, '2026-02-08 17:32:55');
INSERT INTO `tb_tag` VALUES (10, 'Vite', 9, '2026-02-08 17:32:55');
INSERT INTO `tb_tag` VALUES (11, 'Tailwind CSS', 7, '2026-02-08 17:32:55');
INSERT INTO `tb_tag` VALUES (12, 'Element Plus', 5, '2026-02-08 17:32:55');

-- ----------------------------
-- 表结构：tb_user_achievement
-- ----------------------------
DROP TABLE IF EXISTS `tb_user_achievement`;
CREATE TABLE `tb_user_achievement`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `achievement_id` bigint NOT NULL COMMENT '成就ID',
  `unlock_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '解锁时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_achievement`(`user_id` ASC, `achievement_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户成就表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_user_achievement
-- ----------------------------

-- ----------------------------
-- 表结构：tb_user_check_in_stats
-- ----------------------------
DROP TABLE IF EXISTS `tb_user_check_in_stats`;
CREATE TABLE `tb_user_check_in_stats`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `total_days` int NULL DEFAULT 0 COMMENT '累计签到天数',
  `consecutive_days` int NULL DEFAULT 0 COMMENT '连续签到天数',
  `max_consecutive_days` int NULL DEFAULT 0 COMMENT '最大连续签到天数',
  `last_check_in_date` date NULL DEFAULT NULL COMMENT '最后签到日期',
  `total_points` int NULL DEFAULT 0 COMMENT '累计获得积分',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_id`(`user_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 25 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户签到统计表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_user_check_in_stats
-- ----------------------------
INSERT INTO `tb_user_check_in_stats` VALUES (24, 7, 1, 1, 1, '2026-03-21', 5, '2026-03-21 13:11:30', '2026-03-21 13:11:30');

-- ----------------------------
-- 表结构：tb_user_checkin
-- ----------------------------
DROP TABLE IF EXISTS `tb_user_checkin`;
CREATE TABLE `tb_user_checkin`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `checkin_date` date NOT NULL COMMENT '签到日期',
  `consecutive_days` int NOT NULL DEFAULT 1 COMMENT '连续签到天数',
  `total_days` int NOT NULL DEFAULT 1 COMMENT '累计签到天数',
  `reward_points` int NOT NULL DEFAULT 0 COMMENT '获得积分',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '签到时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_date`(`user_id` ASC, `checkin_date` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_checkin_date`(`checkin_date` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户签到表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_user_checkin
-- ----------------------------

-- ----------------------------
-- 表结构：tb_user_follow
-- ----------------------------
DROP TABLE IF EXISTS `tb_user_follow`;
CREATE TABLE `tb_user_follow`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `follower_id` bigint NOT NULL COMMENT '关注者ID',
  `following_id` bigint NOT NULL COMMENT '被关注者ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_follow`(`follower_id` ASC, `following_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户关注表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_user_follow
-- ----------------------------

-- ----------------------------
-- 表结构：tb_user_level
-- ----------------------------
DROP TABLE IF EXISTS `tb_user_level`;
CREATE TABLE `tb_user_level`  (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '等级ID',
  `level` int NOT NULL COMMENT '等级数值',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '等级名称',
  `icon` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '等级图标',
  `color` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '等级颜色',
  `min_points` int NOT NULL DEFAULT 0 COMMENT '最低积分要求',
  `min_check_in_days` int NULL DEFAULT 0 COMMENT '最低签到天数要求',
  `min_articles` int NULL DEFAULT 0 COMMENT '最低发文数要求',
  `min_comments` int NULL DEFAULT 0 COMMENT '最低评论数要求',
  `privileges` json NULL COMMENT '等级特权（JSON格式）',
  `rewards` json NULL COMMENT '升级奖励（JSON格式）',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '等级描述',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序',
  `is_active` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_level`(`level` ASC) USING BTREE,
  INDEX `idx_min_points`(`min_points` ASC) USING BTREE,
  INDEX `idx_sort_order`(`sort_order` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户等级配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_user_level
-- ----------------------------
INSERT INTO `tb_user_level` VALUES (1, 1, '种子', '🌰', '#94a3b8', 0, 0, 0, 0, '{\"dailyPostLimit\": 3, \"dailyCommentLimit\": 20}', '{\"points\": 5}', '新注册用户默认等级', 0, 1, '2026-03-05 12:11:41', '2026-03-05 12:14:02');
INSERT INTO `tb_user_level` VALUES (2, 2, '发芽', '🌱', '#22c55e', 100, 2, 1, 5, '{\"canUploadImage\": true, \"dailyPostLimit\": 5, \"dailyCommentLimit\": 50}', '{\"points\": 10}', '初步活跃用户', 10, 1, '2026-03-05 12:11:41', '2026-03-05 12:13:50');
INSERT INTO `tb_user_level` VALUES (3, 3, '生长', '🌿', '#3b82f6', 300, 7, 3, 20, '{\"canUploadImage\": true, \"dailyPostLimit\": 8, \"dailyCommentLimit\": 100}', '{\"badge\": \"活跃作者\", \"points\": 20}', '稳定产出内容', 20, 1, '2026-03-05 12:11:41', '2026-03-05 12:11:41');
INSERT INTO `tb_user_level` VALUES (4, 4, '茂盛', '🌳', '#a855f7', 700, 15, 8, 50, '{\"canPinArticle\": true, \"dailyPostLimit\": 12, \"dailyCommentLimit\": 160}', '{\"points\": 35}', '具有一定影响力', 30, 1, '2026-03-05 12:11:41', '2026-03-05 12:11:41');
INSERT INTO `tb_user_level` VALUES (5, 5, '繁荣', '🌲', '#f59e0b', 1500, 30, 15, 120, '{\"canPinArticle\": true, \"dailyPostLimit\": 20, \"canCreateColumn\": true, \"dailyCommentLimit\": 240}', '{\"title\": \"优质作者\", \"points\": 60}', '核心活跃用户', 40, 1, '2026-03-05 12:11:41', '2026-03-05 12:11:41');
INSERT INTO `tb_user_level` VALUES (6, 6, '荣耀', '🏆', '#ef4444', 3000, 60, 30, 260, '{\"canRecommend\": true, \"canPinArticle\": true, \"dailyPostLimit\": 40, \"canCreateColumn\": true, \"dailyCommentLimit\": 400}', '{\"title\": \"社区贡献者\", \"points\": 100}', '高等级贡献者', 50, 1, '2026-03-05 12:11:41', '2026-03-05 12:11:41');

-- ----------------------------
-- 表结构：tb_user_level_log
-- ----------------------------
DROP TABLE IF EXISTS `tb_user_level_log`;
CREATE TABLE `tb_user_level_log`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `old_level` int NOT NULL COMMENT '旧等级',
  `new_level` int NOT NULL COMMENT '新等级',
  `reason` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '升级原因',
  `points_at_upgrade` int NULL DEFAULT NULL COMMENT '升级时的积分',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '升级时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_create_time`(`create_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户等级变更记录表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_user_level_log
-- ----------------------------
INSERT INTO `tb_user_level_log` VALUES (1, 7, 1, 2, '管理员直接调整等级为 Lv.2 发芽', 160, '2026-03-21 13:09:20');

-- ----------------------------
-- 表结构：tb_user_points
-- ----------------------------
DROP TABLE IF EXISTS `tb_user_points`;
CREATE TABLE `tb_user_points`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `total_points` int NOT NULL DEFAULT 0 COMMENT '总积分',
  `available_points` int NOT NULL DEFAULT 0 COMMENT '可用积分',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_id`(`user_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户积分表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_user_points
-- ----------------------------

-- ----------------------------
-- 表结构：tb_user_role
-- ----------------------------
DROP TABLE IF EXISTS `tb_user_role`;
CREATE TABLE `tb_user_role`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_role`(`user_id` ASC, `role_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_role_id`(`role_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 12 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户角色关联表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_user_role
-- ----------------------------
INSERT INTO `tb_user_role` VALUES (1, 1, 2, '2026-01-30 12:08:16');
INSERT INTO `tb_user_role` VALUES (11, 7, 2, '2026-03-21 11:34:16');

-- ----------------------------
-- 表结构：tb_user_wallet
-- ----------------------------
DROP TABLE IF EXISTS `tb_user_wallet`;
CREATE TABLE `tb_user_wallet`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `currency_id` int NOT NULL COMMENT '货币类型ID',
  `balance` decimal(20, 2) NULL DEFAULT 0.00 COMMENT '余额',
  `frozen_amount` decimal(20, 2) NULL DEFAULT 0.00 COMMENT '冻结金额',
  `total_income` decimal(20, 2) NULL DEFAULT 0.00 COMMENT '累计收入',
  `total_expense` decimal(20, 2) NULL DEFAULT 0.00 COMMENT '累计支出',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_currency`(`user_id` ASC, `currency_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_currency_id`(`currency_id` ASC) USING BTREE,
  INDEX `idx_user_balance`(`user_id` ASC, `balance` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 13 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户钱包表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_user_wallet
-- ----------------------------

-- ----------------------------
-- 表结构：tb_wallet_transaction
-- ----------------------------
DROP TABLE IF EXISTS `tb_wallet_transaction`;
CREATE TABLE `tb_wallet_transaction`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `currency_id` int NOT NULL COMMENT '货币类型ID',
  `transaction_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '交易类型（INCOME-收入, EXPENSE-支出, TRANSFER-转账, EXCHANGE-兑换）',
  `amount` decimal(20, 2) NOT NULL COMMENT '交易金额',
  `balance_before` decimal(20, 2) NOT NULL COMMENT '交易前余额',
  `balance_after` decimal(20, 2) NOT NULL COMMENT '交易后余额',
  `source` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '来源（CHECK_IN-签到, REWARD-奖励, PURCHASE-购买等）',
  `source_id` bigint NULL DEFAULT NULL COMMENT '来源ID（如签到记录ID）',
  `related_user_id` bigint NULL DEFAULT NULL COMMENT '关联用户ID（转账时使用）',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_currency_id`(`currency_id` ASC) USING BTREE,
  INDEX `idx_transaction_type`(`transaction_type` ASC) USING BTREE,
  INDEX `idx_source`(`source` ASC) USING BTREE,
  INDEX `idx_create_time`(`create_time` ASC) USING BTREE,
  INDEX `idx_user_time_type`(`user_id` ASC, `create_time` ASC, `transaction_type` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '钱包交易记录表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：tb_wallet_transaction
-- ----------------------------

-- ----------------------------
-- 表结构：third_party_account
-- ----------------------------
DROP TABLE IF EXISTS `third_party_account`;
CREATE TABLE `third_party_account`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '关联的本地用户ID',
  `provider_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '提供商类型: QQ/WECHAT/EMAIL/WECHAT_MP',
  `provider_user_id` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '提供商用户唯一标识(openid/email)',
  `provider_nickname` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '提供商用户昵称',
  `provider_avatar_url` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '提供商用户头像URL',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_provider_user`(`provider_type` ASC, `provider_user_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  CONSTRAINT `fk_tpa_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '第三方账号绑定表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 表数据：third_party_account
-- ----------------------------

-- ----------------------------
-- 视图结构：v_article_detail
-- ----------------------------
DROP VIEW IF EXISTS `v_article_detail`;
CREATE ALGORITHM = UNDEFINED SQL SECURITY DEFINER VIEW `v_article_detail` AS select `a`.`id` AS `id`,`a`.`title` AS `title`,`a`.`summary` AS `summary`,`a`.`content_md` AS `content_md`,`a`.`content_html` AS `content_html`,`a`.`cover` AS `cover`,`a`.`author_id` AS `author_id`,`u`.`username` AS `author_username`,`u`.`nickname` AS `author_nickname`,`u`.`avatar_url` AS `author_avatar`,`u`.`avatar_color` AS `author_color`,`a`.`category_id` AS `category_id`,`ac`.`name` AS `category_name`,`ac`.`color` AS `category_color`,`ac`.`slug` AS `category_slug`,`a`.`views` AS `views`,`a`.`likes` AS `likes`,`a`.`collections` AS `collections`,`a`.`comments` AS `comments`,`a`.`read_time` AS `read_time`,`a`.`status` AS `status`,`a`.`is_top` AS `is_top`,`a`.`is_official` AS `is_official`,`a`.`is_featured` AS `is_featured`,`a`.`create_time` AS `create_time`,`a`.`update_time` AS `update_time` from ((`tb_article` `a` left join `sys_user` `u` on((`a`.`author_id` = `u`.`id`))) left join `tb_article_category` `ac` on((`a`.`category_id` = `ac`.`id`)));

-- ----------------------------
-- 视图结构：v_column_detail
-- ----------------------------
DROP VIEW IF EXISTS `v_column_detail`;
CREATE ALGORITHM = UNDEFINED SQL SECURITY DEFINER VIEW `v_column_detail` AS select `pc`.`id` AS `id`,`pc`.`name` AS `name`,`pc`.`description` AS `description`,`pc`.`cover` AS `cover`,`pc`.`author_id` AS `author_id`,`u`.`username` AS `author_username`,`u`.`nickname` AS `author_nickname`,`u`.`avatar_url` AS `author_avatar`,`u`.`avatar_color` AS `author_color`,`pc`.`is_public` AS `is_public`,`pc`.`view_count` AS `view_count`,coalesce(`cs`.`article_count`,0) AS `article_count`,coalesce(`cs`.`subscriber_count`,0) AS `subscriber_count`,`pc`.`create_time` AS `create_time`,`pc`.`update_time` AS `update_time` from ((`tb_personal_column` `pc` left join `sys_user` `u` on((`pc`.`author_id` = `u`.`id`))) left join `tb_column_stats` `cs` on((`pc`.`id` = `cs`.`column_id`)));

-- ----------------------------
-- 存储过程结构：sp_add_currency
-- ----------------------------
DROP PROCEDURE IF EXISTS `sp_add_currency`;
delimiter ;;
CREATE PROCEDURE `sp_add_currency`(IN p_user_id BIGINT,
    IN p_currency_id INT,
    IN p_amount DECIMAL(20, 2),
    IN p_source VARCHAR(100),
    IN p_source_id BIGINT,
    IN p_remark VARCHAR(500))
BEGIN
    DECLARE v_balance_before DECIMAL(20, 2);
    DECLARE v_balance_after DECIMAL(20, 2);
    DECLARE v_max_amount DECIMAL(20, 2);

    -- 获取当前余额和最大限制
    SELECT balance,
           (SELECT max_amount FROM tb_currency_type WHERE id = p_currency_id)
    INTO v_balance_before, v_max_amount
    FROM tb_user_wallet
    WHERE user_id = p_user_id AND currency_id = p_currency_id;

    -- 如果钱包不存在，先创建
    IF v_balance_before IS NULL THEN
        INSERT INTO tb_user_wallet (user_id, currency_id, balance)
        VALUES (p_user_id, p_currency_id, 0);
        SET v_balance_before = 0;
    END IF;

    -- 计算新余额
    SET v_balance_after = v_balance_before + p_amount;

    -- 检查最大限制
    IF v_max_amount IS NOT NULL AND v_balance_after > v_max_amount THEN
        SET v_balance_after = v_max_amount;
        SET p_amount = v_max_amount - v_balance_before;
    END IF;

    -- 更新钱包余额
    UPDATE tb_user_wallet
    SET balance = v_balance_after,
        total_income = total_income + p_amount
    WHERE user_id = p_user_id AND currency_id = p_currency_id;

    -- 记录交易
    INSERT INTO tb_wallet_transaction (
        user_id, currency_id, transaction_type, amount,
        balance_before, balance_after, source, source_id, remark
    ) VALUES (
        p_user_id, p_currency_id, 'INCOME', p_amount,
        v_balance_before, v_balance_after, p_source, p_source_id, p_remark
    );
END
;;
delimiter ;

-- ----------------------------
-- 存储过程结构：sp_check_and_upgrade_user_level
-- ----------------------------
DROP PROCEDURE IF EXISTS `sp_check_and_upgrade_user_level`;
delimiter ;;
CREATE PROCEDURE `sp_check_and_upgrade_user_level`(IN p_user_id BIGINT)
BEGIN
    DECLARE v_current_level INT;
    DECLARE v_current_points INT;
    DECLARE v_check_in_days INT;
    DECLARE v_article_count INT;
    DECLARE v_comment_count INT;
    DECLARE v_new_level INT;
    DECLARE v_new_level_name VARCHAR(50);
    DECLARE v_reward_points INT;

    -- 获取用户当前信息
    SELECT COALESCE(level, 1), COALESCE(points, 0)
    INTO v_current_level, v_current_points
    FROM sys_user
    WHERE id = p_user_id;

    -- 获取签到天数
    SELECT COALESCE(total_days, 0)
    INTO v_check_in_days
    FROM tb_user_check_in_stats
    WHERE user_id = p_user_id;

    -- 获取发文数
    SELECT COUNT(*)
    INTO v_article_count
    FROM tb_article
    WHERE author_id = p_user_id AND status = 1;

    -- 获取评论数
    SELECT COUNT(*)
    INTO v_comment_count
    FROM tb_article_comment
    WHERE user_id = p_user_id;

    -- 查找符合条件的最高等级
    SELECT level, name, JSON_EXTRACT(rewards, '$.points')
    INTO v_new_level, v_new_level_name, v_reward_points
    FROM tb_user_level
    WHERE is_active = 1
        AND min_points <= v_current_points
        AND min_check_in_days <= v_check_in_days
        AND min_articles <= v_article_count
        AND min_comments <= v_comment_count
        AND level > v_current_level
    ORDER BY level DESC
    LIMIT 1;

    -- 如果找到更高等级，执行升级
    IF v_new_level IS NOT NULL AND v_new_level > v_current_level THEN
        -- 更新用户等级
        UPDATE sys_user
        SET level = v_new_level,
            points = points + COALESCE(v_reward_points, 0)
        WHERE id = p_user_id;

        -- 记录升级日志
        INSERT INTO tb_user_level_log (user_id, old_level, new_level, reason, points_at_upgrade)
        VALUES (p_user_id, v_current_level, v_new_level,
                CONCAT('升级到 ', v_new_level_name), v_current_points);
    END IF;
END
;;
delimiter ;

-- ----------------------------
-- 存储过程结构：sp_deduct_currency
-- ----------------------------
DROP PROCEDURE IF EXISTS `sp_deduct_currency`;
delimiter ;;
CREATE PROCEDURE `sp_deduct_currency`(IN p_user_id BIGINT,
    IN p_currency_id INT,
    IN p_amount DECIMAL(20, 2),
    IN p_source VARCHAR(100),
    IN p_source_id BIGINT,
    IN p_remark VARCHAR(500))
BEGIN
    DECLARE v_balance_before DECIMAL(20, 2);
    DECLARE v_balance_after DECIMAL(20, 2);

    -- 获取当前余额
    SELECT balance
    INTO v_balance_before
    FROM tb_user_wallet
    WHERE user_id = p_user_id AND currency_id = p_currency_id;

    -- 检查余额是否足够
    IF v_balance_before IS NULL OR v_balance_before < p_amount THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '余额不足';
    END IF;

    -- 计算新余额
    SET v_balance_after = v_balance_before - p_amount;

    -- 更新钱包余额
    UPDATE tb_user_wallet
    SET balance = v_balance_after,
        total_expense = total_expense + p_amount
    WHERE user_id = p_user_id AND currency_id = p_currency_id;

    -- 记录交易
    INSERT INTO tb_wallet_transaction (
        user_id, currency_id, transaction_type, amount,
        balance_before, balance_after, source, source_id, remark
    ) VALUES (
        p_user_id, p_currency_id, 'EXPENSE', p_amount,
        v_balance_before, v_balance_after, p_source, p_source_id, p_remark
    );
END
;;
delimiter ;

-- ----------------------------
-- 存储过程结构：sp_init_user_wallet
-- ----------------------------
DROP PROCEDURE IF EXISTS `sp_init_user_wallet`;
delimiter ;;
CREATE PROCEDURE `sp_init_user_wallet`(IN p_user_id BIGINT)
BEGIN
    DECLARE done INT DEFAULT FALSE;
    DECLARE v_currency_id INT;
    DECLARE v_initial_amount DECIMAL(20, 2);
    DECLARE cur CURSOR FOR
        SELECT id, initial_amount
        FROM tb_currency_type
        WHERE is_active = 1;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = TRUE;

    OPEN cur;
    read_loop: LOOP
        FETCH cur INTO v_currency_id, v_initial_amount;
        IF done THEN
            LEAVE read_loop;
        END IF;

        -- 插入钱包记录（如果不存在）
        INSERT INTO tb_user_wallet (user_id, currency_id, balance, total_income)
        VALUES (p_user_id, v_currency_id, v_initial_amount, v_initial_amount)
        ON DUPLICATE KEY UPDATE user_id = user_id;

        -- 如果有初始金额，记录交易
        IF v_initial_amount > 0 THEN
            INSERT INTO tb_wallet_transaction (
                user_id, currency_id, transaction_type, amount,
                balance_before, balance_after, source, remark
            ) VALUES (
                p_user_id, v_currency_id, 'INCOME', v_initial_amount,
                0, v_initial_amount, 'INITIAL', '初始化钱包'
            );
        END IF;
    END LOOP;
    CLOSE cur;
END
;;
delimiter ;

-- ----------------------------
-- 触发器结构：表 sys_user
-- ----------------------------
DROP TRIGGER IF EXISTS `trg_init_wallet_after_user_register`;
delimiter ;;
CREATE TRIGGER `trg_init_wallet_after_user_register` AFTER INSERT ON `sys_user` FOR EACH ROW BEGIN
    CALL sp_init_user_wallet(NEW.id);
END
;;
delimiter ;

-- ----------------------------
-- 触发器结构：表 tb_article
-- ----------------------------
DROP TRIGGER IF EXISTS `trg_article_category_insert`;
delimiter ;;
CREATE TRIGGER `trg_article_category_insert` AFTER INSERT ON `tb_article` FOR EACH ROW BEGIN
    IF NEW.category_id IS NOT NULL AND NEW.status = 1 THEN
        UPDATE tb_article_category
        SET article_count = article_count + 1
        WHERE id = NEW.category_id;
    END IF;
END
;;
delimiter ;

-- ----------------------------
-- 触发器结构：表 tb_article
-- ----------------------------
DROP TRIGGER IF EXISTS `trg_check_level_after_article`;
delimiter ;;
CREATE TRIGGER `trg_check_level_after_article` AFTER INSERT ON `tb_article` FOR EACH ROW BEGIN
    -- 只有发布状态的文章才触发等级检查
    IF NEW.status = 1 THEN
        CALL sp_check_and_upgrade_user_level(NEW.author_id);
    END IF;
END
;;
delimiter ;

-- ----------------------------
-- 触发器结构：表 tb_article
-- ----------------------------
DROP TRIGGER IF EXISTS `trg_article_category_update`;
delimiter ;;
CREATE TRIGGER `trg_article_category_update` AFTER UPDATE ON `tb_article` FOR EACH ROW BEGIN
    -- 旧分类减1
    IF OLD.category_id IS NOT NULL AND OLD.status = 1 THEN
        UPDATE tb_article_category
        SET article_count = GREATEST(0, article_count - 1)
        WHERE id = OLD.category_id;
    END IF;

    -- 新分类加1
    IF NEW.category_id IS NOT NULL AND NEW.status = 1 THEN
        UPDATE tb_article_category
        SET article_count = article_count + 1
        WHERE id = NEW.category_id;
    END IF;
END
;;
delimiter ;

-- ----------------------------
-- 触发器结构：表 tb_article
-- ----------------------------
DROP TRIGGER IF EXISTS `trg_article_category_delete`;
delimiter ;;
CREATE TRIGGER `trg_article_category_delete` AFTER DELETE ON `tb_article` FOR EACH ROW BEGIN
    IF OLD.category_id IS NOT NULL AND OLD.status = 1 THEN
        UPDATE tb_article_category
        SET article_count = GREATEST(0, article_count - 1)
        WHERE id = OLD.category_id;
    END IF;
END
;;
delimiter ;

-- ----------------------------
-- 触发器结构：表 tb_article_collection
-- ----------------------------
DROP TRIGGER IF EXISTS `trg_article_collection_insert`;
delimiter ;;
CREATE TRIGGER `trg_article_collection_insert` AFTER INSERT ON `tb_article_collection` FOR EACH ROW BEGIN
    UPDATE tb_article SET collections = collections + 1 WHERE id = NEW.article_id;
END
;;
delimiter ;

-- ----------------------------
-- 触发器结构：表 tb_article_collection
-- ----------------------------
DROP TRIGGER IF EXISTS `trg_article_collection_delete`;
delimiter ;;
CREATE TRIGGER `trg_article_collection_delete` AFTER DELETE ON `tb_article_collection` FOR EACH ROW BEGIN
    UPDATE tb_article SET collections = GREATEST(0, collections - 1) WHERE id = OLD.article_id;
END
;;
delimiter ;

-- ----------------------------
-- 触发器结构：表 tb_article_comment
-- ----------------------------
DROP TRIGGER IF EXISTS `trg_article_comment_insert`;
delimiter ;;
CREATE TRIGGER `trg_article_comment_insert` AFTER INSERT ON `tb_article_comment` FOR EACH ROW BEGIN
    IF NEW.is_deleted = 0 THEN
        UPDATE tb_article SET comments = comments + 1 WHERE id = NEW.article_id;
    END IF;
END
;;
delimiter ;

-- ----------------------------
-- 触发器结构：表 tb_article_comment
-- ----------------------------
DROP TRIGGER IF EXISTS `trg_article_comment_update`;
delimiter ;;
CREATE TRIGGER `trg_article_comment_update` AFTER UPDATE ON `tb_article_comment` FOR EACH ROW BEGIN
    IF OLD.is_deleted = 0 AND NEW.is_deleted = 1 THEN
        UPDATE tb_article SET comments = GREATEST(0, comments - 1) WHERE id = NEW.article_id;
    ELSEIF OLD.is_deleted = 1 AND NEW.is_deleted = 0 THEN
        UPDATE tb_article SET comments = comments + 1 WHERE id = NEW.article_id;
    END IF;
END
;;
delimiter ;

-- ----------------------------
-- 触发器结构：表 tb_check_in
-- ----------------------------
DROP TRIGGER IF EXISTS `trg_check_in_after_insert`;
delimiter ;;
CREATE TRIGGER `trg_check_in_after_insert` AFTER INSERT ON `tb_check_in` FOR EACH ROW BEGIN
    -- 更新用户积分（使用 sys_user 表）
    UPDATE `sys_user`
    SET `points` = COALESCE(`points`, 0) + NEW.reward_points,
        `experience` = COALESCE(`experience`, 0) + NEW.reward_points
    WHERE `id` = NEW.user_id;

    -- 更新或插入签到统计
    INSERT INTO `tb_user_check_in_stats` (
        `user_id`,
        `total_days`,
        `consecutive_days`,
        `max_consecutive_days`,
        `last_check_in_date`,
        `total_points`
    ) VALUES (
        NEW.user_id,
        1,
        NEW.consecutive_days,
        NEW.consecutive_days,
        NEW.check_in_date,
        NEW.reward_points
    )
    ON DUPLICATE KEY UPDATE
        `total_days` = `total_days` + 1,
        `consecutive_days` = NEW.consecutive_days,
        `max_consecutive_days` = GREATEST(`max_consecutive_days`, NEW.consecutive_days),
        `last_check_in_date` = NEW.check_in_date,
        `total_points` = `total_points` + NEW.reward_points;
END
;;
delimiter ;

-- ----------------------------
-- 触发器结构：表 tb_check_in
-- ----------------------------
DROP TRIGGER IF EXISTS `trg_check_level_after_check_in`;
delimiter ;;
CREATE TRIGGER `trg_check_level_after_check_in` AFTER INSERT ON `tb_check_in` FOR EACH ROW BEGIN
    -- 调用等级检查存储过程
    CALL sp_check_and_upgrade_user_level(NEW.user_id);
END
;;
delimiter ;

-- ----------------------------
-- 触发器结构：表 tb_column_article_rel
-- ----------------------------
DROP TRIGGER IF EXISTS `trg_column_article_insert`;
delimiter ;;
CREATE TRIGGER `trg_column_article_insert` AFTER INSERT ON `tb_column_article_rel` FOR EACH ROW BEGIN
    INSERT INTO tb_column_stats (column_id, article_count)
    VALUES (NEW.column_id, 1)
    ON DUPLICATE KEY UPDATE article_count = article_count + 1;
END
;;
delimiter ;

-- ----------------------------
-- 触发器结构：表 tb_column_article_rel
-- ----------------------------
DROP TRIGGER IF EXISTS `trg_column_article_delete`;
delimiter ;;
CREATE TRIGGER `trg_column_article_delete` AFTER DELETE ON `tb_column_article_rel` FOR EACH ROW BEGIN
    UPDATE tb_column_stats
    SET article_count = GREATEST(0, article_count - 1)
    WHERE column_id = OLD.column_id;
END
;;
delimiter ;

-- ----------------------------
-- 触发器结构：表 tb_column_subscription
-- ----------------------------
DROP TRIGGER IF EXISTS `trg_column_subscription_insert`;
delimiter ;;
CREATE TRIGGER `trg_column_subscription_insert` AFTER INSERT ON `tb_column_subscription` FOR EACH ROW BEGIN
    INSERT INTO tb_column_stats (column_id, subscriber_count)
    VALUES (NEW.column_id, 1)
    ON DUPLICATE KEY UPDATE subscriber_count = subscriber_count + 1;
END
;;
delimiter ;

-- ----------------------------
-- 触发器结构：表 tb_column_subscription
-- ----------------------------
DROP TRIGGER IF EXISTS `trg_column_subscription_delete`;
delimiter ;;
CREATE TRIGGER `trg_column_subscription_delete` AFTER DELETE ON `tb_column_subscription` FOR EACH ROW BEGIN
    UPDATE tb_column_stats
    SET subscriber_count = GREATEST(0, subscriber_count - 1)
    WHERE column_id = OLD.column_id;
END
;;
delimiter ;

SET FOREIGN_KEY_CHECKS = 1;
