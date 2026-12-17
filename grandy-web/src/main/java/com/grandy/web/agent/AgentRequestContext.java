package com.grandy.web.agent;

import java.util.Set;

/**
 * 当前 Agent 请求的上下文，通过 AgentScope RuntimeContext 跨线程传递给工具调用。
 */
public record AgentRequestContext(
        long userId,
        String userName,
        String sessionId,
        boolean isAdmin,
        Set<String> permissions
) {
    public boolean hasPermission(String perm) {
        return isAdmin || (permissions != null && (permissions.contains(perm) || permissions.contains("*")));
    }
}
