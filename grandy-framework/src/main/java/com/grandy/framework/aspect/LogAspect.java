package com.grandy.framework.aspect;

import cn.dev33.satoken.stp.StpUtil;
import com.alibaba.fastjson2.JSONArray;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.service.AsyncLogService;
import com.grandy.framework.util.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NamedThreadLocal;
import org.springframework.stereotype.Component;

import java.util.*;

import static cn.dev33.satoken.spring.SpringMVCUtil.getRequest;


@Aspect
@Component
public class LogAspect {
    //根据注解@Log，使用aop记录日志OperLog

    private static final Logger log = LoggerFactory.getLogger(LogAspect.class);
    private final AsyncLogService asyncLogService;

    public LogAspect(AsyncLogService asyncLogService) {
        this.asyncLogService = asyncLogService;
    }

    /**
     * 计算操作消耗时间
     */
    private static final ThreadLocal<Long> TIME_THREADLOCAL = new NamedThreadLocal<>("Cost Time");

    @Before(value = "@annotation(controllerLog)")
    public void doBefore(JoinPoint joinPoint, Log controllerLog) {
        TIME_THREADLOCAL.set(System.currentTimeMillis());
    }

    /**
     * 处理完请求后执行
     *
     * @param joinPoint 切点
     */
    @AfterReturning(pointcut = "@annotation(controllerLog)", returning = "jsonResult")
    public void doAfterReturning(JoinPoint joinPoint, Log controllerLog, Object jsonResult) {
        handleLog(joinPoint, controllerLog, null, jsonResult);
    }

    /**
     * 拦截异常操作
     *
     * @param joinPoint 切点
     * @param e         异常
     */
    @AfterThrowing(value = "@annotation(controllerLog)", throwing = "e")
    public void doAfterThrowing(JoinPoint joinPoint, Log controllerLog, Exception e) {
        handleLog(joinPoint, controllerLog, e, null);
    }

    protected void handleLog(final JoinPoint joinPoint, Log controllerLog, final Exception e, Object jsonResult) {
        try {
            HttpServletRequest request = getRequest();
            Long startTime = TIME_THREADLOCAL.get();
            Map<String, String[]> parameterMap = null;
            String requestMethod = null;
            String requestUri = null;
            String operIp = null;
            if (request != null) {
                requestMethod = request.getMethod();
                requestUri = request.getRequestURI();
                operIp = IpUtils.getIpAddr(request);
                Map<String, String[]> rawMap = request.getParameterMap();
                if (rawMap != null && !rawMap.isEmpty()) {
                    parameterMap = new HashMap<>(rawMap.size());
                    for (Map.Entry<String, String[]> entry : rawMap.entrySet()) {
                        String[] value = entry.getValue();
                        parameterMap.put(entry.getKey(), value == null ? null : Arrays.copyOf(value, value.length));
                    }
                }
            }
            Set<String> roleKeys = (Set<String>) StpUtil.getSession().get("roleKeys");
            String userName = (String) StpUtil.getSession().get("userName");
            Object[] args = joinPoint.getArgs();
            asyncLogService.saveLog(joinPoint, controllerLog, e, jsonResult, startTime,
                    requestMethod, requestUri, operIp, parameterMap, args, roleKeys, userName);
        } catch (Exception exp) {
            // 记录本地异常日志
            log.error("异常信息:{}", exp.getMessage());
        } finally {
            TIME_THREADLOCAL.remove();
        }
    }
}
