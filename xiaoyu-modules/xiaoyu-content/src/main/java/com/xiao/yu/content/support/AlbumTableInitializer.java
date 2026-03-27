package com.xiao.yu.content.support;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlbumTableInitializer {

    private static final String CREATE_ALBUM_TABLE_SQL = """
            CREATE TABLE IF NOT EXISTS `tb_album` (
              `id` bigint NOT NULL AUTO_INCREMENT,
              `title` varchar(100) NOT NULL COMMENT '相册标题',
              `subtitle` varchar(120) DEFAULT NULL COMMENT '副标题',
              `description` varchar(500) DEFAULT NULL COMMENT '相册描述',
              `cover_url` varchar(500) DEFAULT NULL COMMENT '封面图',
              `hero_image_url` varchar(500) DEFAULT NULL COMMENT '顶部横幅图片',
              `hero_video_url` varchar(500) DEFAULT NULL COMMENT '顶部横幅视频',
              `is_public` tinyint NOT NULL DEFAULT '1' COMMENT '是否公开: 0-私密, 1-公开',
              `password_protected` tinyint NOT NULL DEFAULT '0' COMMENT '是否启用访问密码',
              `password_hash` varchar(255) DEFAULT NULL COMMENT '密码哈希',
              `sort_order` int NOT NULL DEFAULT '0' COMMENT '排序值',
              `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
              `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
              PRIMARY KEY (`id`),
              KEY `idx_public_sort_create` (`is_public`,`sort_order`,`create_time` DESC)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='相册表'
            """;

    private static final String CREATE_ALBUM_PHOTO_TABLE_SQL = """
            CREATE TABLE IF NOT EXISTS `tb_album_photo` (
              `id` bigint NOT NULL AUTO_INCREMENT,
              `album_id` bigint NOT NULL COMMENT '相册ID',
              `image_url` varchar(500) NOT NULL COMMENT '图片地址',
              `title` varchar(120) DEFAULT NULL COMMENT '图片标题',
              `category` varchar(60) DEFAULT NULL COMMENT '图片分类',
              `location` varchar(120) DEFAULT NULL COMMENT '拍摄地点',
              `sort_order` int NOT NULL DEFAULT '0' COMMENT '排序值',
              `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
              `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
              PRIMARY KEY (`id`),
              KEY `idx_album_sort_create` (`album_id`,`sort_order`,`create_time` DESC)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='相册图片表'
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
            jdbcTemplate.execute(CREATE_ALBUM_TABLE_SQL);
            jdbcTemplate.execute(CREATE_ALBUM_PHOTO_TABLE_SQL);
            addColumnIfMissing("tb_album", "hero_image_url",
                    "ALTER TABLE `tb_album` ADD COLUMN `hero_image_url` varchar(500) DEFAULT NULL COMMENT '顶部横幅图片' AFTER `cover_url`");
            addColumnIfMissing("tb_album", "hero_video_url",
                    "ALTER TABLE `tb_album` ADD COLUMN `hero_video_url` varchar(500) DEFAULT NULL COMMENT '顶部横幅视频' AFTER `hero_image_url`");
            initialized = true;
            log.info("[AlbumTableInitializer] 已确认 tb_album / tb_album_photo 存在");
        }
    }

    private void addColumnIfMissing(String tableName, String columnName, String alterSql) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                Integer.class,
                tableName,
                columnName
        );
        if (count != null && count == 0) {
            jdbcTemplate.execute(alterSql);
        }
    }
}
