package com.grandy.web.agent;

import com.alibaba.fastjson2.JSON;
import com.grandy.framework.util.RedisUtil;
import com.grandy.web.service.*;
import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.message.TextBlock;
import io.agentscope.core.message.ToolResultBlock;
import io.agentscope.core.message.ToolResultState;
import io.agentscope.core.message.ToolUseBlock;
import io.agentscope.core.tool.ToolCallParam;
import io.agentscope.core.tool.Toolkit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doAnswer;

class MesAgentToolsRuntimeContextTest {

    private final Map<String, Object> fakeRedis = new ConcurrentHashMap<>();
    private Toolkit toolkit;

    @BeforeEach
    void setUp() {
        RedisUtil redisUtil = Mockito.mock(RedisUtil.class);
        doAnswer(inv -> {
            fakeRedis.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(redisUtil).setCacheObject(anyString(), any(), anyLong(), any(TimeUnit.class));

        MesAgentActionService actionService = new MesAgentActionService(
                redisUtil,
                new MesAgentProperties(),
                Mockito.mock(MesWorkOrderService.class),
                Mockito.mock(MesWorkReportService.class),
                Mockito.mock(MesExceptionService.class),
                Mockito.mock(MesInventoryTxnService.class)
        );

        MesAgentTools tools = new MesAgentTools(
                Mockito.mock(MesWorkOrderService.class),
                Mockito.mock(MesWorkReportService.class),
                Mockito.mock(MesQualityRecordService.class),
                Mockito.mock(MesExceptionService.class),
                Mockito.mock(MesMaterialService.class),
                Mockito.mock(MesBomService.class),
                Mockito.mock(MesRouteService.class),
                Mockito.mock(MesEquipmentService.class),
                Mockito.mock(MesInventoryService.class),
                Mockito.mock(MesTraceRecordService.class),
                Mockito.mock(MesDefectCodeService.class),
                Mockito.mock(MesDispatchTaskService.class),
                Mockito.mock(MesEquipmentOeeService.class),
                Mockito.mock(MesInspectionService.class),
                actionService
        );

        toolkit = new Toolkit();
        toolkit.registerTool(tools);
    }

    @Test
    void buildRuntimeContext_carriesRequestContextByType() {
        AgentRequestContext ctx = new AgentRequestContext(
                42L, "operator", "session-1", false, Set.of("mes:agent:chat")
        );

        RuntimeContext runtimeContext = MesAgentService.buildRuntimeContext(ctx);

        assertEquals("42", runtimeContext.getUserId());
        assertEquals("session-1", runtimeContext.getSessionId());
        assertSame(ctx, runtimeContext.get(AgentRequestContext.class));
    }

    @Test
    void toolkitInvocation_passesRequestContextAndCreatesPendingActionWhenPermitted() {
        AgentRequestContext ctx = new AgentRequestContext(
                42L, "operator", "session-1", false,
                Set.of("mes:agent:action", "mes:exception:add")
        );

        ToolResultBlock result = invokeReportException(ctx, "call-1");

        assertNotEquals(ToolResultState.ERROR, result.getState());
        String output = textOf(result);
        String actionId = MesAgentService.extractPendingActionId(output);
        assertNotNull(actionId, output);
        Object stored = fakeRedis.get("grandy:mes:agent:action:" + actionId);
        assertNotNull(stored);
        MesAgentActionService.PendingAction action = JSON.parseObject(
                String.valueOf(stored), MesAgentActionService.PendingAction.class
        );
        assertEquals(42L, action.getUserId());
        assertEquals("session-1", action.getSessionId());
        assertEquals("mes:exception:add", action.getRequiredPermission());
        assertEquals("PENDING", action.getStatus());
    }

    @Test
    void extractPendingActionId_supportsEncodedAndRawJson() {
        String json = "{\"requiresConfirmation\":true,\"actionId\":\"abc123\"}";

        assertEquals("abc123", MesAgentService.extractPendingActionId(json));
        assertEquals("abc123", MesAgentService.extractPendingActionId(JSON.toJSONString(json)));
        assertNull(MesAgentService.extractPendingActionId(
                "{\"requiresConfirmation\":false,\"actionId\":\"abc123\"}"
        ));
        assertNull(MesAgentService.extractPendingActionId("not json"));
    }

    @Test
    void toolkitInvocation_deniesBeforeCreatingPendingActionWhenPermissionMissing() {
        AgentRequestContext ctx = new AgentRequestContext(
                42L, "operator", "session-1", false, Set.of("mes:agent:chat")
        );

        ToolResultBlock result = invokeReportException(ctx, "call-2");

        assertEquals(ToolResultState.ERROR, result.getState());
        assertTrue(textOf(result).contains("mes:exception:add"), textOf(result));
        assertTrue(fakeRedis.isEmpty(), "权限不足时不应创建待确认动作");
    }

    private ToolResultBlock invokeReportException(AgentRequestContext ctx, String toolCallId) {
        Map<String, Object> input = Map.of(
                "title", "线边缺料异常",
                "exceptionType", "MATERIAL",
                "severity", "HIGH",
                "description", "线边库存不足"
        );
        ToolUseBlock call = ToolUseBlock.builder()
                .id(toolCallId)
                .name("report_exception")
                .input(input)
                .build();
        ToolCallParam param = ToolCallParam.builder()
                .toolUseBlock(call)
                .input(input)
                .runtimeContext(MesAgentService.buildRuntimeContext(ctx))
                .build();
        return toolkit.callTool(param).block();
    }

    private String textOf(ToolResultBlock result) {
        assertNotNull(result);
        return result.getOutput().stream()
                .filter(TextBlock.class::isInstance)
                .map(block -> ((TextBlock) block).getText())
                .collect(Collectors.joining("\n"));
    }
}
