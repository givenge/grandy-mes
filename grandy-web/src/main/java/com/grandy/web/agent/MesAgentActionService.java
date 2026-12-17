package com.grandy.web.agent;

import com.alibaba.fastjson2.JSON;
import com.grandy.framework.exception.BusinessException;
import com.grandy.framework.exception.ResultCode;
import com.grandy.framework.util.RedisUtil;
import com.grandy.web.domain.dto.*;
import com.grandy.web.service.MesExceptionService;
import com.grandy.web.service.MesInventoryTxnService;
import com.grandy.web.service.MesWorkOrderService;
import com.grandy.web.service.MesWorkReportService;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 受控写操作两段式确认服务：
 * 1. Agent 调用写工具时仅创建待确认动作并存入 Redis（不直接落库）；
 * 2. 前端弹出确认弹窗，用户确认后二次校验归属与权限再调用 MES Service 执行落库。
 * 决策依据见 .agents/notes/implemented/agent/2026-12-17-agentscope-mes-integration.md
 */
@Service
@RequiredArgsConstructor
public class MesAgentActionService {

    private static final String ACTION_KEY_PREFIX = "grandy:mes:agent:action:";
    private static final String SESSION_ACTIONS_PREFIX = "grandy:mes:agent:session_actions:";

    private final RedisUtil redisUtil;
    private final MesAgentProperties properties;
    private final MesWorkOrderService workOrderService;
    private final MesWorkReportService workReportService;
    private final MesExceptionService exceptionService;
    private final MesInventoryTxnService inventoryTxnService;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PendingAction {
        private String actionId;
        private long userId;
        private String userName;
        private String sessionId;
        private String toolName;
        private String requiredPermission;
        private String title;
        private String summary;
        private Map<String, Object> payload;
        private String status; // PENDING, CONFIRMED, REJECTED
        private String createdAt;
    }

    public PendingAction createPendingAction(
            AgentRequestContext ctx,
            String toolName,
            String requiredPermission,
            String title,
            String summary,
            Map<String, Object> payload
    ) {
        if (ctx == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "未获取到登录用户上下文");
        }
        if (!ctx.hasPermission("mes:agent:action") || !ctx.hasPermission(requiredPermission)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "缺少执行该操作所需权限: " + requiredPermission);
        }
        String actionId = UUID.randomUUID().toString().replace("-", "");
        PendingAction action = new PendingAction(
                actionId,
                ctx.userId(),
                ctx.userName(),
                ctx.sessionId(),
                toolName,
                requiredPermission,
                title,
                summary,
                payload,
                "PENDING",
                LocalDateTime.now().toString()
        );
        redisUtil.setCacheObject(ACTION_KEY_PREFIX + actionId, JSON.toJSONString(action), properties.getActionTtlSeconds(), TimeUnit.SECONDS);
        redisUtil.setCacheObject(SESSION_ACTIONS_PREFIX + ctx.userId() + ":" + ctx.sessionId() + ":" + actionId, actionId, properties.getActionTtlSeconds(), TimeUnit.SECONDS);
        return action;
    }

    public PendingAction getAction(String actionId) {
        Object raw = redisUtil.getCacheObject(ACTION_KEY_PREFIX + actionId);
        if (raw == null) {
            return null;
        }
        return JSON.parseObject(raw.toString(), PendingAction.class);
    }

    public Map<String, Object> confirmAction(String actionId, long currentUserId, boolean isAdmin, Set<String> perms) {
        PendingAction action = getAction(actionId);
        if (action == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "待确认操作不存在或已过期");
        }
        if (action.getUserId() != currentUserId && !isAdmin) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权确认其他用户的待执行操作");
        }
        if (!"PENDING".equals(action.getStatus())) {
            throw new BusinessException(ResultCode.FAIL, "该操作已处理，当前状态: " + action.getStatus());
        }
        boolean allowed = isAdmin || (hasPermission(perms, "mes:agent:action") && hasPermission(perms, action.getRequiredPermission()));
        if (!allowed) {
            throw new BusinessException(ResultCode.FORBIDDEN, "当前账号缺少权限: " + action.getRequiredPermission());
        }

        Object result = executePayload(action);
        action.setStatus("CONFIRMED");
        redisUtil.setCacheObject(ACTION_KEY_PREFIX + actionId, JSON.toJSONString(action), properties.getActionTtlSeconds(), TimeUnit.SECONDS);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("actionId", actionId);
        resp.put("status", "CONFIRMED");
        resp.put("toolName", action.getToolName());
        resp.put("result", result);
        return resp;
    }

    private boolean hasPermission(Set<String> perms, String permission) {
        return perms != null && (perms.contains("*") || perms.contains(permission));
    }

    public Map<String, Object> rejectAction(String actionId, long currentUserId, boolean isAdmin) {
        PendingAction action = getAction(actionId);
        if (action == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "待确认操作不存在或已过期");
        }
        if (action.getUserId() != currentUserId && !isAdmin) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权取消其他用户的待执行操作");
        }
        action.setStatus("REJECTED");
        redisUtil.setCacheObject(ACTION_KEY_PREFIX + actionId, JSON.toJSONString(action), properties.getActionTtlSeconds(), TimeUnit.SECONDS);
        return Map.of("actionId", actionId, "status", "REJECTED");
    }

    private Object executePayload(PendingAction action) {
        Map<String, Object> p = action.getPayload();
        return switch (action.getToolName()) {
            case "draft_work_order" -> {
                MesWorkOrderSaveInput input = new MesWorkOrderSaveInput();
                input.setMaterialId(toLong(p.get("materialId")));
                if (p.get("routeId") != null) input.setRouteId(toLong(p.get("routeId")));
                if (p.get("workshopId") != null) input.setWorkshopId(toLong(p.get("workshopId")));
                input.setPlanQty(toBigDecimal(p.get("planQty")));
                if (p.get("priority") != null) input.setPriority(toInt(p.get("priority")));
                if (p.get("remark") != null) input.setRemark(String.valueOf(p.get("remark")));
                Long id = workOrderService.insertMesWorkOrder(input);
                yield Map.of("workOrderId", id, "message", "生产工单草稿创建成功");
            }
            case "submit_work_report" -> {
                MesWorkReportSaveInput input = new MesWorkReportSaveInput();
                input.setWorkOrderId(toLong(p.get("workOrderId")));
                if (p.get("processId") != null) input.setProcessId(toLong(p.get("processId")));
                if (p.get("workstationId") != null) input.setWorkstationId(toLong(p.get("workstationId")));
                input.setQualifiedQty(toBigDecimal(p.get("qualifiedQty")));
                if (p.get("unqualifiedQty") != null) input.setUnqualifiedQty(toBigDecimal(p.get("unqualifiedQty")));
                if (p.get("workHours") != null) input.setWorkHours(toBigDecimal(p.get("workHours")));
                input.setOperatorName(p.get("operatorName") != null ? String.valueOf(p.get("operatorName")) : action.getUserName());
                if (p.get("batchNo") != null) input.setBatchNo(String.valueOf(p.get("batchNo")));
                if (p.get("remark") != null) input.setRemark(String.valueOf(p.get("remark")));
                Long id = workReportService.insertMesWorkReport(input);
                yield Map.of("reportId", id, "message", "工序报工提交成功");
            }
            case "report_exception" -> {
                MesExceptionSaveInput input = new MesExceptionSaveInput();
                input.setTitle(String.valueOf(p.get("title")));
                if (p.get("exceptionType") != null) input.setExceptionType(String.valueOf(p.get("exceptionType")));
                if (p.get("severity") != null) input.setSeverity(String.valueOf(p.get("severity")));
                if (p.get("workOrderId") != null) input.setWorkOrderId(toLong(p.get("workOrderId")));
                if (p.get("workstationId") != null) input.setWorkstationId(toLong(p.get("workstationId")));
                if (p.get("equipmentId") != null) input.setEquipmentId(toLong(p.get("equipmentId")));
                if (p.get("description") != null) input.setDescription(String.valueOf(p.get("description")));
                input.setReporterName(action.getUserName());
                Long id = exceptionService.insertMesException(input);
                yield Map.of("exceptionId", id, "message", "生产异常已登记");
            }
            case "request_material_issue" -> {
                MesInventoryTxnSaveInput input = new MesInventoryTxnSaveInput();
                input.setTxnType("ISSUE");
                input.setMaterialId(toLong(p.get("materialId")));
                if (p.get("workOrderId") != null) input.setWorkOrderId(toLong(p.get("workOrderId")));
                if (p.get("location") != null) input.setLocation(String.valueOf(p.get("location")));
                if (p.get("batchNo") != null) input.setBatchNo(String.valueOf(p.get("batchNo")));
                input.setChangeQty(toBigDecimal(p.get("qty")));
                input.setOperatorName(action.getUserName());
                if (p.get("remark") != null) input.setRemark(String.valueOf(p.get("remark")));
                Long id = inventoryTxnService.executeInventoryTxn(input);
                yield Map.of("txnId", id, "message", "线边领料出库成功");
            }
            default -> throw new BusinessException(ResultCode.PARAM_ERROR, "不支持的操作类型: " + action.getToolName());
        };
    }

    private Long toLong(Object v) {
        return v == null ? null : Long.parseLong(String.valueOf(v));
    }

    private Integer toInt(Object v) {
        return v == null ? null : Integer.parseInt(String.valueOf(v));
    }

    private BigDecimal toBigDecimal(Object v) {
        return v == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(v));
    }
}
