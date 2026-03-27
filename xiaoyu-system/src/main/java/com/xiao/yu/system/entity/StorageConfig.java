package com.xiao.yu.system.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 存储配置实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_storage_config")
public class StorageConfig {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String storageType;
    private Boolean isActive;
    private String endpoint;
    private String accessKey;
    private String secretKey;
    private String bucketName;
    private String customDomain;
    private String region;
    private String pathPrefix;
    private String localPath;
    private String localUrlPrefix;
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
