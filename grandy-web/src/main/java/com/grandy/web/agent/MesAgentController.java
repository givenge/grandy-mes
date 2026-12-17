package com.grandy.web.agent;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.annotation.RateLimit;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.web.domain.dto.AgentChatRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/agent")
public class MesAgentController {

    private final MesAgentService agentService;
    private final MesAgentActionService actionService;
    private final MesInspectionService inspectionService;

    @SaCheckPermission("mes:agent:chat")
    @GetMapping("/status")
    public Result<Map<String, Object>> status() {
        return Result.ok(agentService.getAgentStatus());
    }

    @SaCheckPermission("mes:agent:chat")
    @GetMapping("/sessions")
    public Result<List<Map<String, Object>>> sessions() {
        return Result.ok(agentService.listSessions(StpUtil.getLoginIdAsLong()));
    }

    @SaCheckPermission("mes:agent:chat")
    @GetMapping("/sessions/{sessionId}/messages")
    public Result<List<Map<String, Object>>> sessionMessages(@PathVariable String sessionId) {
        return Result.ok(agentService.getSessionMessages(StpUtil.getLoginIdAsLong(), sessionId));
    }

    @SaCheckPermission("mes:agent:chat")
    @DeleteMapping("/sessions/{sessionId}")
    public Result<Void> deleteSession(@PathVariable String sessionId) {
        agentService.deleteSession(StpUtil.getLoginIdAsLong(), sessionId);
        return Result.ok();
    }

    @RateLimit(key = "rate:agent:chat:", windowSeconds = 60, maxRequests = 30, byUser = true, message = "AI 对话频率过高，请稍后再试")
    @SaCheckPermission("mes:agent:chat")
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamChat(@Valid @RequestBody AgentChatRequest request) {
        long userId = StpUtil.getLoginIdAsLong();
        String userName = String.valueOf(StpUtil.getSession().get("userName"));
        String sessionId = StrUtil.isNotBlank(request.getSessionId())
                ? request.getSessionId().trim()
                : UUID.randomUUID().toString().replace("-", "");
        boolean isAdmin = StpUtil.hasRole("admin");
        Set<String> permissions = new HashSet<>(StpUtil.getPermissionList());
        AgentRequestContext ctx = new AgentRequestContext(userId, userName, sessionId, isAdmin, permissions);
        return agentService.streamChat(ctx, request.getMessage());
    }

    @SaCheckPermission("mes:agent:chat")
    @GetMapping("/inspection/latest")
    public Result<Map<String, Object>> latestInspection() {
        return Result.ok(inspectionService.getLatestBrief());
    }

    @SaCheckPermission("mes:agent:chat")
    @Log(title = "MES智能巡检", businessType = BusinessType.OTHER)
    @PostMapping("/inspection/run")
    public Result<Map<String, Object>> runInspection() {
        return Result.ok(inspectionService.runInspectionBrief(StpUtil.getLoginIdAsLong(), true));
    }

    @SaCheckPermission("mes:agent:action")
    @Log(title = "Agent受控操作确认", businessType = BusinessType.UPDATE)
    @PostMapping("/action/{actionId}/confirm")
    public Result<Map<String, Object>> confirmAction(@PathVariable String actionId) {
        long userId = StpUtil.getLoginIdAsLong();
        boolean isAdmin = StpUtil.hasRole("admin");
        Set<String> perms = new HashSet<>(StpUtil.getPermissionList());
        return Result.ok(actionService.confirmAction(actionId, userId, isAdmin, perms));
    }

    @SaCheckPermission("mes:agent:action")
    @Log(title = "Agent受控操作拒绝", businessType = BusinessType.UPDATE)
    @PostMapping("/action/{actionId}/reject")
    public Result<Map<String, Object>> rejectAction(@PathVariable String actionId) {
        long userId = StpUtil.getLoginIdAsLong();
        boolean isAdmin = StpUtil.hasRole("admin");
        return Result.ok(actionService.rejectAction(actionId, userId, isAdmin));
    }
}
