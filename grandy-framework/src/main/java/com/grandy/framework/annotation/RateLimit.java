package com.grandy.framework.annotation;

import java.lang.annotation.*;

/**
 * 生产接口限流注解（支持按 IP 或登录用户维度限流）
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {

    /**
     * 限流键前缀
     */
    String key() default "rate_limit:";

    /**
     * 时间窗口（秒）
     */
    int windowSeconds() default 60;

    /**
     * 窗口内允许的最大请求次数
     */
    int maxRequests() default 30;

    /**
     * 是否按登录用户限流（false 时按客户端 IP 限流）
     */
    boolean byUser() default false;

    /**
     * 触发限流时的提示语
     */
    String message() default "请求过于频繁，请稍后再试";
}
