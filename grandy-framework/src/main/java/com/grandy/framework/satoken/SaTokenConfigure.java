package com.grandy.framework.satoken;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sa-Token 配置
 *
 * @author grandy
 */
@Configuration
@RequiredArgsConstructor
public class SaTokenConfigure implements WebMvcConfigurer {

    private final SaTokenProperties saTokenProperties;

    /**
     * 注册 Sa-Token 拦截器，打开注解式鉴权功能。
     * SseEmitter 异步完成时会触发 ASYNC/ERROR 二次分发，此时 SaTokenContextFilter 不再重复初始化上下文，
     * 仅对原始 REQUEST 分发执行登录与注解鉴权即可。
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        SaInterceptor saInterceptor = new SaInterceptor(handler -> StpUtil.checkLogin()) {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
                if (request.getDispatcherType() != DispatcherType.REQUEST) {
                    return true;
                }
                return super.preHandle(request, response, handler);
            }
        };
        registry.addInterceptor(saInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(saTokenProperties.getExcludePaths());
    }
}