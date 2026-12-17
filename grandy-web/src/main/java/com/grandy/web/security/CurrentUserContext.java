package com.grandy.web.security;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;

/**
 * 当前登录用户上下文工具（身份绑定与车间级数据隔离）
 */
public final class CurrentUserContext {

    private CurrentUserContext() {}

    public static boolean isLoggedIn() {
        try {
            return StpUtil.isLogin();
        } catch (Exception ignored) {
            return false;
        }
    }

    public static boolean isAdmin() {
        if (!isLoggedIn()) return false;
        try {
            return StpUtil.hasRole("admin");
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * 获取当前登录人展示名（优先 nickName，其次 userName）
     */
    public static String currentDisplayName() {
        if (!isLoggedIn()) return "";
        try {
            SaSession session = StpUtil.getSession();
            Object nick = session.get("nickName");
            if (nick != null && StrUtil.isNotBlank(String.valueOf(nick))) {
                return String.valueOf(nick).trim();
            }
            Object user = session.get("userName");
            return user != null ? String.valueOf(user).trim() : "";
        } catch (Exception ignored) {
            return "";
        }
    }

    /**
     * 生产环境身份绑定：优先使用当前登录人姓名，未登录（如单测/定时任务）时回退为传入值
     */
    public static String bindOperatorName(String fallback) {
        String current = currentDisplayName();
        if (StrUtil.isNotBlank(current)) {
            return current;
        }
        return StrUtil.nullToEmpty(fallback).trim();
    }

    /**
     * 车间级数据隔离：
     * - 管理员或未绑定特定车间的账号返回 null（全厂可见）
     * - 绑定特定车间的账号返回其 workshopId
     */
    public static Long scopedWorkshopId() {
        if (!isLoggedIn() || isAdmin()) {
            return null;
        }
        try {
            Object val = StpUtil.getSession().get("workshopId");
            if (val instanceof Number num) {
                return num.longValue();
            }
            if (val != null && StrUtil.isNotBlank(String.valueOf(val))) {
                return Long.parseLong(String.valueOf(val).trim());
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
