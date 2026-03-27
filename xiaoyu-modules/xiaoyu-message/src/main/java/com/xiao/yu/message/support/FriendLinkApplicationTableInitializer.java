package com.xiao.yu.message.support;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class FriendLinkApplicationTableInitializer {

    private static final String CREATE_TABLE_SQL = """
            CREATE TABLE IF NOT EXISTS `tb_friend_link_application` (
              `id` bigint NOT NULL AUTO_INCREMENT,
              `user_id` bigint DEFAULT NULL COMMENT '提交用户ID',
              `site_name` varchar(120) NOT NULL COMMENT '站点名称',
              `site_url` varchar(255) NOT NULL COMMENT '站点地址',
              `site_logo` varchar(255) DEFAULT NULL COMMENT '站点Logo',
              `site_description` varchar(500) NOT NULL COMMENT '站点简介',
              `contact_name` varchar(80) DEFAULT NULL COMMENT '联系人称呼',
              `contact_email` varchar(120) NOT NULL COMMENT '联系邮箱',
              `rss_url` varchar(255) DEFAULT NULL COMMENT 'RSS 地址',
              `tags` varchar(255) DEFAULT NULL COMMENT '标签',
              `remark` varchar(500) DEFAULT NULL COMMENT '补充说明',
              `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态: 0-待处理, 1-已通过, 2-已拒绝',
              `imported` tinyint(1) DEFAULT '0' COMMENT '是否已导入友链列表: 0-否, 1-是',
              `reviewed_by` bigint DEFAULT NULL COMMENT '处理人ID',
              `reviewed_time` datetime DEFAULT NULL COMMENT '处理时间',
              `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
              `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
              PRIMARY KEY (`id`),
              KEY `idx_status_create_time` (`status`,`create_time` DESC),
              KEY `idx_user_id` (`user_id`),
              KEY `idx_site_url` (`site_url`(191))
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='友链申请表'
            """;

    private static final String ADD_IMPORTED_COLUMN_SQL = """
            ALTER TABLE `tb_friend_link_application` 
            ADD COLUMN `imported` tinyint(1) DEFAULT '0' COMMENT '是否已导入友链列表: 0-否, 1-是'
            """;

    private final JdbcTemplate jdbcTemplate;

    private final Object initMonitor = new Object();

    private volatile boolean initialized;

    public void ensureInitialized() {
        if (initialized) {
            return;
        }
        synchronized (initMonitor) {
            if (initialized) {
                return;
            }
            jdbcTemplate.execute(CREATE_TABLE_SQL);
            try {
                jdbcTemplate.execute(ADD_IMPORTED_COLUMN_SQL);
            } catch (Exception e) {
                log.debug("[FriendLinkApplicationTableInitializer] imported 列已存在或添加失败: {}", e.getMessage());
            }
            initialized = true;
            log.info("[FriendLinkApplicationTableInitializer] 已确认 tb_friend_link_application 存在");
        }
    }
}
