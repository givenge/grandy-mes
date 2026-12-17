package com.grandy.framework.file.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "oss")
public class OssConfigurationProperties {
    /**
     * 对象存储服务的ip
     */
    private String prefix;
    /**
     * 对象存储服务地址
     */
    private String endPoint;
    /**
     * accessKey
     */
    private String accessKeyId;
    /**
     * accessKey secret
     */
    private String accessKeySecret;
    /**
     * 存储桶名称
     */
    private String bucketName;


}