package com.grandy.web.agent;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.grandy.framework.exception.BusinessException;
import com.grandy.framework.exception.ResultCode;
import com.grandy.framework.util.RedisUtil;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.event.*;
import io.agentscope.core.message.ContentBlock;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import io.agentscope.core.message.TextBlock;
import io.agentscope.core.message.ThinkingBlock;
import io.agentscope.core.message.ToolResultBlock;
import io.agentscope.core.message.ToolUseBlock;
import io.agentscope.core.message.UserMessage;
import io.agentscope.core.state.AgentState;
import io.agentscope.core.state.AgentStateStore;
import io.agentscope.core.tool.Toolkit;
import io.agentscope.extensions.model.openai.OpenAIChatModel;
import io.agentscope.extensions.redis.state.RedisAgentStateStore;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 基于 AgentScope-Java 2.0.5 的 MES 智能体运行时服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MesAgentService {

    private static final String USER_SESSIONS_KEY_PREFIX = "grandy:mes:agent:user_sessions:";
    private static final String SESSION_HISTORY_KEY_PREFIX = "grandy:mes:agent:history:";
    private static final String SYSTEM_PROMPT = """
            你是 MES AGENT 智能制造助手，面向工厂计划员、产线主管、质检员与设备工程师。
            你的职责：
            1. 优先调用只读工具获取真实的工单进度、良率统计、质检与异常记录、BOM/工艺路线、设备状态和线边库存，再基于真实数据给出简洁、可执行的分析结论。
            2. 当用户明确要求创建工单、报工、上报异常或领料时，调用对应的受控写操作工具发起待确认操作，并在回复中简要说明等待用户在确认弹窗中确认，切勿声称数据已直接写入。
            3. 如工具返回权限不足或数据不存在，请直接如实说明，不要编造数据。
            4. 回复尽量精炼、条理清晰，使用中文。
            """;

    private final MesAgentProperties properties;
    private final MesAgentTools mesAgentTools;
    private final MesAgentActionService actionService;
    private final RedisUtil redisUtil;

    @Value("${spring.data.redis.host:localhost}")
    private String redisHost;

    @Value("${spring.data.redis.port:6379}")
    private int redisPort;

    @Value("${spring.data.redis.database:0}")
    private int redisDatabase;

    @Value("${spring.data.redis.password:}")
    private String redisPassword;

    private volatile RedisClient lettuceClient;
    private volatile AgentStateStore stateStore;
    private volatile ReActAgent agent;

    public Map<String, Object> getAgentStatus() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("enabled", properties.isEnabled());
        status.put("configured", StrUtil.isNotBlank(properties.getApiKey()));
        status.put("baseUrl", properties.getBaseUrl());
        status.put("modelName", properties.getModelName());
        status.put("framework", "AgentScope-Java 2.0.5");
        return status;
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> listSessions(long userId) {
        Object raw = redisUtil.getCacheObject(USER_SESSIONS_KEY_PREFIX + userId);
        if (raw == null) {
            return Collections.emptyList();
        }
        return JSON.parseObject(raw.toString(), List.class);
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getSessionMessages(long userId, String sessionId) {
        String key = SESSION_HISTORY_KEY_PREFIX + userId + ":" + sessionId;
        Object raw = redisUtil.getCacheObject(key);
        if (raw != null) {
            return JSON.parseObject(raw.toString(), List.class);
        }
        // 回退从 AgentScope RedisAgentStateStore 中读取已有会话上下文
        try {
            AgentState state = getOrCreateAgent().getAgentState(String.valueOf(userId), sessionId);
            if (state == null || state.getContext() == null) {
                return Collections.emptyList();
            }
            List<Map<String, Object>> result = new ArrayList<>();
            Map<String, Map<String, Object>> toolStepIndex = new HashMap<>();
            int idx = 0;
            for (Msg m : state.getContext()) {
                if (m.getRole() == MsgRole.TOOL) {
                    // 回填工具执行结果到对应的 tool step
                    for (ToolResultBlock tr : m.getContentBlocks(ToolResultBlock.class)) {
                        Map<String, Object> step = toolStepIndex.get(tr.getId());
                        if (step != null) {
                            step.put("output", extractToolResultText(tr));
                            if (tr.getState() != null) {
                                step.put("status", tr.getState().name());
                            }
                        }
                    }
                    continue;
                }
                if (m.getRole() != MsgRole.USER && m.getRole() != MsgRole.ASSISTANT) {
                    continue;
                }
                String text = m.getTextContent() != null ? m.getTextContent().trim() : "";
                if (m.getRole() == MsgRole.USER) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", "hist_" + (idx++));
                    item.put("role", "user");
                    item.put("content", text);
                    item.put("createdAt", formatTime(m.getTimestamp()));
                    result.add(item);
                } else {
                    List<Map<String, Object>> newSteps = new ArrayList<>();
                    for (ThinkingBlock tb : m.getContentBlocks(ThinkingBlock.class)) {
                        Map<String, Object> s = new LinkedHashMap<>();
                        s.put("id", "th_" + idx + "_" + newSteps.size());
                        s.put("kind", "thinking");
                        s.put("name", "Thinking");
                        s.put("thinking", tb.getThinking() != null ? tb.getThinking() : "");
                        s.put("status", "SUCCESS");
                        newSteps.add(s);
                    }
                    for (ToolUseBlock tb : m.getContentBlocks(ToolUseBlock.class)) {
                        String callId = tb.getId() != null ? tb.getId() : "tool_" + idx + "_" + newSteps.size();
                        Map<String, Object> s = new LinkedHashMap<>();
                        s.put("id", callId);
                        s.put("kind", "tool");
                        s.put("name", tb.getName());
                        s.put("input", tb.getInput() != null && !tb.getInput().isEmpty() ? JSON.toJSONString(tb.getInput()) : "");
                        s.put("output", "");
                        s.put("status", "SUCCESS");
                        newSteps.add(s);
                        toolStepIndex.put(callId, s);
                    }
                    for (ToolResultBlock tr : m.getContentBlocks(ToolResultBlock.class)) {
                        Map<String, Object> step = toolStepIndex.get(tr.getId());
                        if (step != null) {
                            step.put("output", extractToolResultText(tr));
                            if (tr.getState() != null) {
                                step.put("status", tr.getState().name());
                            }
                        }
                    }
                    // 将同一轮 ReAct 循环中连续的 ASSISTANT 消息（工具调用轮 + 最终回复轮）合并为一条
                    Map<String, Object> last = result.isEmpty() ? null : result.get(result.size() - 1);
                    if (last != null && "assistant".equals(last.get("role"))) {
                        List<Map<String, Object>> mergedSteps = (List<Map<String, Object>>) last.get("steps");
                        mergedSteps.addAll(newSteps);
                        String prevText = String.valueOf(last.get("content"));
                        if (StrUtil.isNotBlank(text)) {
                            last.put("content", StrUtil.isBlank(prevText) ? text : prevText + "\n\n" + text);
                        }
                        if (StrUtil.isNotBlank(m.getTimestamp())) {
                            last.put("createdAt", formatTime(m.getTimestamp()));
                        }
                    } else {
                        Map<String, Object> item = new LinkedHashMap<>();
                        item.put("id", "hist_" + (idx++));
                        item.put("role", "assistant");
                        item.put("content", text);
                        item.put("createdAt", formatTime(m.getTimestamp()));
                        item.put("steps", newSteps);
                        item.put("actions", Collections.emptyList());
                        result.add(item);
                    }
                }
            }
            return result;
        } catch (Exception e) {
            log.warn("从 AgentState 读取历史消息失败: sessionId={}", sessionId, e);
            return Collections.emptyList();
        }
    }

    public void deleteSession(long userId, String sessionId) {
        if (agent != null) {
            agent.clearContext(String.valueOf(userId), sessionId);
        }
        redisUtil.deleteObject(SESSION_HISTORY_KEY_PREFIX + userId + ":" + sessionId);
        List<Map<String, Object>> sessions = new ArrayList<>(listSessions(userId));
        sessions.removeIf(s -> Objects.equals(sessionId, s.get("sessionId")));
        redisUtil.setCacheObject(USER_SESSIONS_KEY_PREFIX + userId, JSON.toJSONString(sessions), 30L, TimeUnit.DAYS);
    }

    public SseEmitter streamChat(AgentRequestContext reqCtx, String message) {
        SseEmitter emitter = new SseEmitter(180_000L);
        if (!properties.isEnabled()) {
            sendErrorAndComplete(emitter, "MES Agent 功能已关闭");
            return emitter;
        }
        if (StrUtil.isBlank(properties.getApiKey())) {
            sendErrorAndComplete(emitter, "尚未配置 mes.agent.api-key（环境变量 MES_AGENT_API_KEY），请在配置文件中设置 OpenAI 兼容模型密钥后使用。");
            return emitter;
        }

        recordSession(reqCtx.userId(), reqCtx.sessionId(), message);

        ReActAgent reactAgent = getOrCreateAgent();
        RuntimeContext runtimeContext = buildRuntimeContext(reqCtx);

        Thread.startVirtualThread(() -> {
            AtomicReference<String> replyIdRef = new AtomicReference<>("");
            StringBuilder toolResultBuf = new StringBuilder();
            StringBuilder assistantTextBuf = new StringBuilder();
            List<Map<String, Object>> steps = new ArrayList<>();
            List<Map<String, Object>> actions = new ArrayList<>();
            String userTime = nowFormatted();
            try {
                reactAgent.streamEvents(new UserMessage("user", message), runtimeContext)
                        .doOnNext(event -> handleEvent(emitter, event, replyIdRef, toolResultBuf, assistantTextBuf, steps, actions))
                        .blockLast();
                appendHistory(reqCtx.userId(), reqCtx.sessionId(), message, userTime, assistantTextBuf.toString(), steps, actions);
                sendEvent(emitter, "done", Map.of(
                        "sessionId", reqCtx.sessionId(),
                        "replyId", replyIdRef.get()
                ));
                emitter.complete();
            } catch (Exception e) {
                log.error("MES Agent streamChat error: sessionId={}", reqCtx.sessionId(), e);
                sendErrorAndComplete(emitter, e.getMessage() != null ? e.getMessage() : "Agent 调用失败");
            }
        });
        return emitter;
    }

    static RuntimeContext buildRuntimeContext(AgentRequestContext reqCtx) {
        return RuntimeContext.builder()
                .userId(String.valueOf(reqCtx.userId()))
                .sessionId(reqCtx.sessionId())
                .put(AgentRequestContext.class, reqCtx)
                .build();
    }

    private void handleEvent(
            SseEmitter emitter,
            AgentEvent event,
            AtomicReference<String> replyIdRef,
            StringBuilder toolResultBuf,
            StringBuilder assistantTextBuf,
            List<Map<String, Object>> steps,
            List<Map<String, Object>> actions
    ) {
        AgentEventType type = event.getType();
        if (type == AgentEventType.THINKING_BLOCK_START) {
            String stepId = "th_" + steps.size();
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("id", stepId);
            s.put("kind", "thinking");
            s.put("name", "Thinking");
            s.put("thinking", "");
            s.put("status", "RUNNING");
            steps.add(s);
            sendEvent(emitter, "thinking_start", Map.of("stepId", stepId));
        } else if (type == AgentEventType.THINKING_BLOCK_DELTA && event instanceof ThinkingBlockDeltaEvent thDelta) {
            String delta = thDelta.getDelta() != null ? thDelta.getDelta() : "";
            Map<String, Object> currentThinking = findLastThinkingStep(steps);
            String stepId;
            if (currentThinking == null) {
                stepId = "th_" + steps.size();
                currentThinking = new LinkedHashMap<>();
                currentThinking.put("id", stepId);
                currentThinking.put("kind", "thinking");
                currentThinking.put("name", "Thinking");
                currentThinking.put("thinking", delta);
                currentThinking.put("status", "RUNNING");
                steps.add(currentThinking);
                sendEvent(emitter, "thinking_start", Map.of("stepId", stepId));
            } else {
                stepId = String.valueOf(currentThinking.get("id"));
                currentThinking.put("thinking", String.valueOf(currentThinking.get("thinking")) + delta);
            }
            sendEvent(emitter, "thinking_delta", Map.of("stepId", stepId, "delta", delta));
        } else if (type == AgentEventType.THINKING_BLOCK_END) {
            Map<String, Object> currentThinking = findLastThinkingStep(steps);
            if (currentThinking != null) {
                currentThinking.put("status", "SUCCESS");
                sendEvent(emitter, "thinking_end", Map.of("stepId", String.valueOf(currentThinking.get("id"))));
            }
        } else if (type == AgentEventType.TEXT_BLOCK_DELTA && event instanceof TextBlockDeltaEvent deltaEvent) {
            replyIdRef.set(deltaEvent.getReplyId());
            if (deltaEvent.getDelta() != null) {
                assistantTextBuf.append(deltaEvent.getDelta());
            }
            sendEvent(emitter, "text_delta", Map.of("delta", deltaEvent.getDelta()));
        } else if (type == AgentEventType.TOOL_RESULT_START) {
            toolResultBuf.setLength(0);
        } else if (type == AgentEventType.TOOL_CALL_START && event instanceof ToolCallStartEvent toolStart) {
            toolResultBuf.setLength(0);
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("id", toolStart.getToolCallId());
            s.put("kind", "tool");
            s.put("name", toolStart.getToolCallName());
            s.put("input", "");
            s.put("output", "");
            s.put("status", "RUNNING");
            steps.add(s);
            sendEvent(emitter, "tool_start", Map.of(
                    "toolCallId", toolStart.getToolCallId(),
                    "name", toolStart.getToolCallName()
            ));
        } else if (type == AgentEventType.TOOL_CALL_DELTA && event instanceof ToolCallDeltaEvent tcDelta) {
            String delta = tcDelta.getDelta() != null ? tcDelta.getDelta() : "";
            for (Map<String, Object> s : steps) {
                if (Objects.equals(s.get("id"), tcDelta.getToolCallId())) {
                    s.put("input", String.valueOf(s.getOrDefault("input", "")) + delta);
                    break;
                }
            }
            sendEvent(emitter, "tool_input_delta", Map.of(
                    "toolCallId", tcDelta.getToolCallId(),
                    "delta", delta
            ));
        } else if (type == AgentEventType.TOOL_RESULT_TEXT_DELTA && event instanceof ToolResultTextDeltaEvent trDelta) {
            toolResultBuf.append(trDelta.getDelta());
        } else if (type == AgentEventType.TOOL_RESULT_END && event instanceof ToolResultEndEvent toolEnd) {
            String rawResult = toolResultBuf.toString();
            String preview = rawResult.length() > 4000 ? rawResult.substring(0, 4000) + "...(已截断)" : rawResult;
            String status = toolEnd.getState() != null ? toolEnd.getState().name() : "SUCCESS";
            for (Map<String, Object> s : steps) {
                if (Objects.equals(s.get("id"), toolEnd.getToolCallId())) {
                    s.put("status", status);
                    s.put("output", preview);
                }
            }
            sendEvent(emitter, "tool_result", Map.of(
                    "toolCallId", toolEnd.getToolCallId(),
                    "name", toolEnd.getToolCallName(),
                    "status", status,
                    "output", preview
            ));
            tryEmitPendingActionConfirm(emitter, rawResult, actions);
            toolResultBuf.setLength(0);
        }
    }

    private Map<String, Object> findLastThinkingStep(List<Map<String, Object>> steps) {
        for (int i = steps.size() - 1; i >= 0; i--) {
            Map<String, Object> s = steps.get(i);
            if ("thinking".equals(s.get("kind")) && "RUNNING".equals(s.get("status"))) {
                return s;
            }
        }
        return null;
    }

    private String extractToolResultText(ToolResultBlock tr) {
        if (tr == null || tr.getOutput() == null) return "";
        StringBuilder sb = new StringBuilder();
        for (ContentBlock cb : tr.getOutput()) {
            if (cb instanceof TextBlock tb && tb.getText() != null) {
                if (!sb.isEmpty()) sb.append("\n");
                sb.append(tb.getText());
            }
        }
        String res = sb.toString();
        return res.length() > 4000 ? res.substring(0, 4000) + "...(已截断)" : res;
    }

    private void tryEmitPendingActionConfirm(SseEmitter emitter, String rawResult, List<Map<String, Object>> actions) {
        String actionId = extractPendingActionId(rawResult);
        if (actionId == null) {
            return;
        }
        MesAgentActionService.PendingAction action = actionService.getAction(actionId);
        if (action != null) {
            Map<String, Object> card = new LinkedHashMap<>();
            card.put("actionId", action.getActionId());
            card.put("toolName", action.getToolName());
            card.put("title", action.getTitle());
            card.put("summary", action.getSummary());
            card.put("payload", action.getPayload());
            card.put("status", action.getStatus());
            actions.add(card);
            sendEvent(emitter, "action_confirm", card);
        }
    }

    static String extractPendingActionId(String rawResult) {
        if (StrUtil.isBlank(rawResult) || !rawResult.contains("requiresConfirmation")) {
            return null;
        }
        try {
            // AgentScope 会把 String 类型的工具返回值再做一次 JSON 编码，这里兼容编码与未编码两种输出
            Object parsed = JSON.parse(rawResult.trim());
            if (parsed instanceof String encoded) {
                parsed = JSON.parse(encoded);
            }
            if (parsed instanceof Map<?, ?> result
                    && Boolean.TRUE.equals(result.get("requiresConfirmation"))
                    && result.get("actionId") != null) {
                return String.valueOf(result.get("actionId"));
            }
        } catch (Exception ignored) {
            // 非 JSON 工具输出直接跳过
        }
        return null;
    }

    private void appendHistory(
            long userId,
            String sessionId,
            String userText,
            String userTime,
            String assistantText,
            List<Map<String, Object>> steps,
            List<Map<String, Object>> actions
    ) {
        try {
            List<Map<String, Object>> history = new ArrayList<>(getSessionMessages(userId, sessionId));
            Map<String, Object> userMsg = new LinkedHashMap<>();
            userMsg.put("id", "u_" + System.currentTimeMillis());
            userMsg.put("role", "user");
            userMsg.put("content", userText);
            userMsg.put("createdAt", userTime);
            history.add(userMsg);

            Map<String, Object> assistantMsg = new LinkedHashMap<>();
            assistantMsg.put("id", "a_" + (System.currentTimeMillis() + 1));
            assistantMsg.put("role", "assistant");
            assistantMsg.put("content", assistantText);
            assistantMsg.put("createdAt", nowFormatted());
            assistantMsg.put("steps", steps);
            assistantMsg.put("actions", actions);
            history.add(assistantMsg);

            redisUtil.setCacheObject(
                    SESSION_HISTORY_KEY_PREFIX + userId + ":" + sessionId,
                    JSON.toJSONString(history),
                    30L,
                    TimeUnit.DAYS
            );
        } catch (Exception e) {
            log.warn("保存会话历史失败: sessionId={}", sessionId, e);
        }
    }

    private String nowFormatted() {
        return java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm:ss"));
    }

    private String formatTime(String ts) {
        if (StrUtil.isBlank(ts)) return "";
        return ts.length() >= 19 ? ts.substring(5, 19) : ts;
    }

    private synchronized ReActAgent getOrCreateAgent() {
        if (agent != null) {
            return agent;
        }
        if (StrUtil.isBlank(properties.getApiKey())) {
            throw new BusinessException(ResultCode.FAIL, "未配置 mes.agent.api-key");
        }
        OpenAIChatModel model = OpenAIChatModel.builder()
                .baseUrl(properties.getBaseUrl())
                .apiKey(properties.getApiKey())
                .modelName(properties.getModelName())
                .stream(true)
                .build();

        Toolkit toolkit = new Toolkit();
        toolkit.registerTool(mesAgentTools);

        ReActAgent.Builder builder = ReActAgent.builder()
                .name("grandy-mes-agent")
                .sysPrompt(SYSTEM_PROMPT)
                .model(model)
                .toolkit(toolkit)
                .maxIters(properties.getMaxIters());

        AgentStateStore store = getOrCreateStateStore();
        if (store != null) {
            builder.stateStore(store);
        }
        agent = builder.build();
        return agent;
    }

    private AgentStateStore getOrCreateStateStore() {
        if (stateStore != null) {
            return stateStore;
        }
        try {
            RedisURI.Builder uriBuilder = RedisURI.builder()
                    .withHost(redisHost)
                    .withPort(redisPort)
                    .withDatabase(redisDatabase);
            if (StrUtil.isNotBlank(redisPassword)) {
                uriBuilder.withPassword(redisPassword.toCharArray());
            }
            lettuceClient = RedisClient.create(uriBuilder.build());
            stateStore = RedisAgentStateStore.builder()
                    .lettuceClient(lettuceClient)
                    .keyPrefix(properties.getSessionKeyPrefix())
                    .build();
        } catch (Exception e) {
            log.warn("初始化 RedisAgentStateStore 失败，将降级为内存会话状态", e);
        }
        return stateStore;
    }

    private void recordSession(long userId, String sessionId, String firstMessage) {
        List<Map<String, Object>> sessions = new ArrayList<>(listSessions(userId));
        boolean exists = sessions.stream().anyMatch(s -> Objects.equals(sessionId, s.get("sessionId")));
        if (!exists) {
            String title = firstMessage.length() > 24 ? firstMessage.substring(0, 24) + "..." : firstMessage;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("sessionId", sessionId);
            item.put("title", title);
            item.put("updatedAt", java.time.LocalDateTime.now().toString());
            sessions.add(0, item);
            if (sessions.size() > 30) {
                sessions = sessions.subList(0, 30);
            }
            redisUtil.setCacheObject(USER_SESSIONS_KEY_PREFIX + userId, JSON.toJSONString(sessions), 30L, TimeUnit.DAYS);
        }
    }

    private void sendEvent(SseEmitter emitter, String eventName, Object data) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(JSON.toJSONString(data)));
        } catch (IOException e) {
            log.debug("SSE client disconnected: {}", e.getMessage());
        }
    }

    private void sendErrorAndComplete(SseEmitter emitter, String message) {
        sendEvent(emitter, "error", Map.of("message", message));
        emitter.complete();
    }

    @PreDestroy
    public void destroy() {
        if (agent != null) {
            try {
                agent.close();
            } catch (Exception ignored) {
            }
        }
        if (lettuceClient != null) {
            try {
                lettuceClient.shutdown();
            } catch (Exception ignored) {
            }
        }
    }
}
