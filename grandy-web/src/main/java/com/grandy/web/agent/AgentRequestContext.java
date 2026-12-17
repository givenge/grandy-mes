package com.grandy.web.agent;

import java.util.Set;

/**
 * 当前 Agent 请求的上下文（在异步 Reactor 线程与工具调用间安全传递登录用户与权限）
 */
public record AgentRequestContext(
        long userId,
        String userName,
        String sessionId,
        boolean isAdmin,
        Set<String> permissions
) {
    private static final ThreadLocal<AgentRequestContext> HOLDER = new ThreadLocal<>();

    public static void set(AgentRequestContext ctx) {
        HOLDER.set(ctx);
    }

    public static AgentRequestContext get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }

    public boolean hasPermission(String perm) {
        return isAdmin || (permissions != null && (permissions.contains(perm) || permissions.contains("*")));
    }
}
