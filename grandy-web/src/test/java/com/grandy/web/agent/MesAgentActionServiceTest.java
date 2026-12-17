package com.grandy.web.agent;

import com.alibaba.fastjson2.JSON;
import com.grandy.framework.exception.BusinessException;
import com.grandy.framework.util.RedisUtil;
import com.grandy.web.service.MesExceptionService;
import com.grandy.web.service.MesInventoryTxnService;
import com.grandy.web.service.MesWorkOrderService;
import com.grandy.web.service.MesWorkReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MesAgentActionServiceTest {

    private RedisUtil redisUtil;
    private MesWorkOrderService workOrderService;
    private MesAgentActionService actionService;
    private final Map<String, Object> fakeRedis = new ConcurrentHashMap<>();

    @BeforeEach
    void setUp() {
        redisUtil = Mockito.mock(RedisUtil.class);
        workOrderService = Mockito.mock(MesWorkOrderService.class);
        MesWorkReportService workReportService = Mockito.mock(MesWorkReportService.class);
        MesExceptionService exceptionService = Mockito.mock(MesExceptionService.class);
        MesInventoryTxnService inventoryTxnService = Mockito.mock(MesInventoryTxnService.class);

        doAnswer(inv -> {
            fakeRedis.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(redisUtil).setCacheObject(anyString(), any(), anyLong(), any(TimeUnit.class));

        when(redisUtil.getCacheObject(anyString())).thenAnswer(inv -> fakeRedis.get(inv.getArgument(0)));

        MesAgentProperties props = new MesAgentProperties();
        actionService = new MesAgentActionService(
                redisUtil, props, workOrderService, workReportService, exceptionService, inventoryTxnService
        );
    }

    @Test
    void createAndConfirmDraftWorkOrder_enforcesOwnershipAndPermissions() {
        AgentRequestContext noPermCtx = new AgentRequestContext(10L, "op", "s1", false, Set.of("mes:agent:chat"));
        assertThrows(BusinessException.class, () -> actionService.createPendingAction(
                noPermCtx, "draft_work_order", "mes:workOrder:add",
                "创建生产工单草稿", "test", Map.of("materialId", 1L, "planQty", 100)
        ));

        AgentRequestContext okCtx = new AgentRequestContext(
                10L, "planner", "s1", false, Set.of("mes:agent:action", "mes:workOrder:add")
        );
        MesAgentActionService.PendingAction pending = actionService.createPendingAction(
                okCtx, "draft_work_order", "mes:workOrder:add",
                "创建生产工单草稿", "物料1 数量100", Map.of("materialId", 1L, "planQty", 100)
        );
        assertEquals("PENDING", pending.getStatus());

        // 其他非管理员用户无权确认
        assertThrows(BusinessException.class, () -> actionService.confirmAction(
                pending.getActionId(), 99L, false, Set.of("mes:agent:action", "mes:workOrder:add")
        ));

        when(workOrderService.insertMesWorkOrder(any())).thenReturn(888L);
        Map<String, Object> confirmed = actionService.confirmAction(
                pending.getActionId(), 10L, false, Set.of("mes:agent:action", "mes:workOrder:add")
        );
        assertEquals("CONFIRMED", confirmed.get("status"));
        verify(workOrderService, times(1)).insertMesWorkOrder(any());

        // 已确认动作不可重复执行
        assertThrows(BusinessException.class, () -> actionService.confirmAction(
                pending.getActionId(), 10L, false, Set.of("mes:agent:action", "mes:workOrder:add")
        ));
    }

    @Test
    void confirmAction_acceptsWildcardPermission() {
        AgentRequestContext ctx = new AgentRequestContext(
                10L, "planner", "s3", false, Set.of("mes:agent:action", "mes:workOrder:add")
        );
        MesAgentActionService.PendingAction pending = actionService.createPendingAction(
                ctx, "draft_work_order", "mes:workOrder:add",
                "创建生产工单草稿", "物料1 数量100", Map.of("materialId", 1L, "planQty", 100)
        );

        when(workOrderService.insertMesWorkOrder(any())).thenReturn(999L);
        Map<String, Object> confirmed = actionService.confirmAction(
                pending.getActionId(), 10L, false, Set.of("*")
        );

        assertEquals("CONFIRMED", confirmed.get("status"));
        verify(workOrderService, times(1)).insertMesWorkOrder(any());
    }

    @Test
    void confirmAction_rejectsWhenRequiredPermissionMissing() {
        AgentRequestContext ctx = new AgentRequestContext(
                10L, "planner", "s4", false, Set.of("mes:agent:action", "mes:workOrder:add")
        );
        MesAgentActionService.PendingAction pending = actionService.createPendingAction(
                ctx, "draft_work_order", "mes:workOrder:add",
                "创建生产工单草稿", "物料1 数量100", Map.of("materialId", 1L, "planQty", 100)
        );

        assertThrows(BusinessException.class, () -> actionService.confirmAction(
                pending.getActionId(), 10L, false, Set.of("mes:agent:action")
        ));
        verify(workOrderService, never()).insertMesWorkOrder(any());
    }

    @Test
    void rejectPendingAction_marksRejected() {
        AgentRequestContext adminCtx = new AgentRequestContext(1L, "admin", "s2", true, Set.of());
        MesAgentActionService.PendingAction pending = actionService.createPendingAction(
                adminCtx, "report_exception", "mes:exception:add",
                "登记生产异常", "设备异响", Map.of("title", "设备异响")
        );
        Map<String, Object> rejected = actionService.rejectAction(pending.getActionId(), 1L, true);
        assertEquals("REJECTED", rejected.get("status"));
        assertEquals("REJECTED", JSON.parseObject(
                String.valueOf(fakeRedis.get("grandy:mes:agent:action:" + pending.getActionId())),
                MesAgentActionService.PendingAction.class
        ).getStatus());
    }
}
