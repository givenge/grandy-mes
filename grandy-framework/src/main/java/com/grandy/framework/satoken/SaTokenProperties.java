package com.grandy.framework.satoken;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Sa-Token 配置属性
 *
 * @author grandy
 */
@Data
@Component
@ConfigurationProperties(prefix = "sa-token")
public class SaTokenProperties {

    /**
     * 排除路径（不需要登录的路径）
     * 支持通配符，如 /user/**, /doc.html
     */
    private String[] excludePaths = new String[0];

    /**
     * 获取排除路径列表
     */
    public List<String> getExcludePathList() {
        return excludePaths != null ? Arrays.asList(excludePaths) : Collections.emptyList();
    }
}