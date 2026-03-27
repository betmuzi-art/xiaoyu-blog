package com.xiao.yu.message.support;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MomentTableInitializer {

    private static final String CREATE_TABLE_SQL = """
            CREATE TABLE IF NOT EXISTS `tb_moment` (
              `id` bigint NOT NULL AUTO_INCREMENT,
              `user_id` bigint NOT NULL COMMENT '发布用户ID',
              `content` varchar(300) NOT NULL COMMENT '说说内容',
              `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态: 0-隐藏, 1-显示',
              `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
              PRIMARY KEY (`id`),
              KEY `idx_user_id` (`user_id`),
              KEY `idx_status_create_time` (`status`,`create_time` DESC)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='说说表'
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
            initialized = true;
            log.info("[MomentTableInitializer] 已确认 tb_moment 存在");
        }
    }
}
