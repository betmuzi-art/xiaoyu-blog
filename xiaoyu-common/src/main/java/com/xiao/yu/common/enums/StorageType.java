package com.xiao.yu.common.enums;

import lombok.Getter;

/**
 * 存储类型枚举
 * 
 * @author xiao
 * @since 1.0.0
 */
@Getter
public enum StorageType {
    
    /**
     * 本地存储
     */
    LOCAL("local", "本地存储"),
    
    /**
     * 阿里云OSS
     */
    ALIYUN_OSS("aliyun-oss", "阿里云OSS"),
    
    /**
     * 腾讯云COS
     */
    TENCENT_COS("tencent-cos", "腾讯云COS"),
    
    /**
     * 七牛云
     */
    QINIU("qiniu", "七牛云"),

    /**
     * MinIO
     */
    MINIO("minio", "MinIO");
    
    private final String code;
    private final String description;
    
    StorageType(String code, String description) {
        this.code = code;
        this.description = description;
    }
    
    /**
     * 根据code获取枚举
     * 
     * @param code 存储类型编码
     * @return 对应的 StorageType 枚举
     * @throws IllegalArgumentException 如果 code 不存在
     */
    public static StorageType fromCode(String code) {
        for (StorageType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("不支持的存储类型: " + code);
    }
}
