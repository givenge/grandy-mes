package com.grandy.framework.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.filter.PropertyPreFilter;
import com.alibaba.fastjson2.filter.SimplePropertyPreFilter;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.domain.Immutables;
import com.grandy.framework.domain.OperLog;
import com.grandy.framework.domain.OperLogDraft;
import com.grandy.framework.enums.OperatorType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.babyfish.jimmer.sql.JSqlClient;
import org.babyfish.jimmer.sql.ast.mutation.SaveMode;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.validation.BindingResult;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.Set;

/**
 * 异步调用日志服务
 */
@Slf4j
@Service
public class AsyncLogService {

    /**
     * 排除敏感属性字段
     */
    private static final String[] EXCLUDE_PROPERTIES = {"password", "oldPassword", "newPassword", "confirmPassword"};

    private final JSqlClient sqlClient;

    public AsyncLogService(JSqlClient sqlClient) {
        this.sqlClient = sqlClient;
    }

    /**
     * 保存系统日志记录
     */
    @Async
    public void saveLog(JoinPoint joinPoint,
                        Log controllerLog,
                        Exception e,
                        Object jsonResult,
                        Long startTime,
                        String requestMethod,
                        String requestUri,
                        String operIp,
                        Map<String, String[]> parameterMap,
                        Object[] args,
                        Set<String> roleKeys,
                        String userName) {
        try {
            int operType = controllerLog.operatorType().ordinal();
            if (CollUtil.isNotEmpty(roleKeys)) {
                if (roleKeys.contains("admin")) {
                    operType = OperatorType.MANAGE.ordinal();
                } else if (roleKeys.contains("user")) {
                    operType = OperatorType.MOBILE.ordinal();
                }
            }
            int finalOperType = operType;
            OperLog operLog = Immutables.createOperLog(
                    draft -> {
                        draft.setTitle(controllerLog.title());
                        draft.setBusinessType(controllerLog.businessType().ordinal());
                        draft.setMethod(joinPoint.getTarget().getClass().getName() + "." + joinPoint.getSignature().getName() + "()");
                        draft.setRequestMethod(requestMethod);
                        draft.setOperatorType(finalOperType);
                        draft.setOperUrl(controllerLog.isSaveRequestData() ? requestUri : null);
                        draft.setOperTime(LocalDateTime.now());
                        if (startTime != null) {
                            draft.setCostTime(System.currentTimeMillis() - startTime);
                        }
                        // 设置IP地址
                        draft.setOperIp(operIp);
                        // 设置操作人员
                        draft.setOperName(userName);
                        if (e != null) {
                            draft.setStatus(1); // 失败
                            draft.setErrorMsg(StrUtil.sub(e.getMessage(), 0, 2000));
                        } else {
                            draft.setStatus(0); // 成功
                        }
                        if (controllerLog.isSaveRequestData()) {
                            setRequestValue(joinPoint, draft, controllerLog.excludeParamNames(), parameterMap, args);
                        }
                        if (controllerLog.isSaveResponseData() && jsonResult != null) {
                            draft.setJsonResult(StrUtil.sub(JSON.toJSONString(jsonResult), 0, 2000));
                        }
                    }
            );
            sqlClient.saveCommand(operLog).setMode(SaveMode.INSERT_ONLY).execute();
        } catch (Exception ex) {
            log.error("保存操作日志失败: {}", ex.getMessage());
        }
    }

    /**
     * 获取请求的参数，放到log中
     *
     * @param operLog 操作日志
     * @throws Exception 异常
     */
    private void setRequestValue(JoinPoint joinPoint,
                                 OperLogDraft operLog,
                                 String[] excludeParamNames,
                                 Map<String, String[]> parameterMap,
                                 Object[] args) throws Exception {
        // 合并全局排除属性和注解排除属性
        String[] allExcludeParams = ArrayUtil.addAll(EXCLUDE_PROPERTIES, excludeParamNames);

        if (MapUtil.isNotEmpty(parameterMap)) {
            String params = JSON.toJSONString(parameterMap, excludePropertyPreFilter(allExcludeParams));
            operLog.setOperParam(StrUtil.sub(params, 0, 2000));
        } else {
            if (ObjectUtil.isNotNull(args)) {
                String params = argsArrayToString(args, allExcludeParams);
                operLog.setOperParam(StrUtil.sub(params, 0, 2000));
            }
        }
    }

    /**
     * 参数拼装
     */
    private String argsArrayToString(Object[] paramsArray, String[] excludeParamNames) {
        StringBuilder params = new StringBuilder();
        if (paramsArray != null) {
            for (Object o : paramsArray) {
                if (ObjectUtil.isNotNull(o) && !isFilterObject(o)) {
                    try {
                        String jsonObj = JSON.toJSONString(o, excludePropertyPreFilter(excludeParamNames));
                        params.append(jsonObj).append(" ");
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        return params.toString().trim();
    }

    /**
     * 忽略敏感属性
     */
    private PropertyPreFilter excludePropertyPreFilter(String[] excludeParamNames) {
        SimplePropertyPreFilter filter = new SimplePropertyPreFilter();
        for (String exclude : excludeParamNames) {
            filter.getExcludes().add(exclude);
        }
        return filter;
    }

    /**
     * 判断是否需要过滤的对象。
     *
     * @param o 对象信息。
     * @return 如果是需要过滤的对象，则返回true；否则返回false。
     */
    @SuppressWarnings("rawtypes")
    private boolean isFilterObject(final Object o) {
        Class<?> clazz = o.getClass();
        if (clazz.isArray()) {
            return clazz.getComponentType().isAssignableFrom(MultipartFile.class);
        } else if (Collection.class.isAssignableFrom(clazz)) {
            Collection collection = (Collection) o;
            for (Object value : collection) {
                return value instanceof MultipartFile;
            }
        } else if (Map.class.isAssignableFrom(clazz)) {
            Map map = (Map) o;
            for (Object value : map.entrySet()) {
                Map.Entry entry = (Map.Entry) value;
                return entry.getValue() instanceof MultipartFile;
            }
        }
        return o instanceof MultipartFile || o instanceof HttpServletRequest || o instanceof HttpServletResponse
                || o instanceof BindingResult;
    }
}

