package com.grandy.web.mqtt;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.grandy.web.service.MesEquipmentOeeService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.mqttv5.client.*;
import org.eclipse.paho.mqttv5.client.persist.MemoryPersistence;
import org.eclipse.paho.mqttv5.common.MqttException;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.eclipse.paho.mqttv5.common.packet.MqttProperties;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 基于 Paho MQTT v5 的产线设备遥测实时采集服务：
 * 订阅主题 grandy/mes/equipment/{equipmentCode}/telemetry，实时更新设备状态并重算 OEE。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MesMqttIngestionService {

    private final MesMqttProperties properties;
    private final MesEquipmentOeeService oeeService;

    private MqttAsyncClient client;
    private volatile boolean connected = false;
    private volatile String lastError = "";
    private volatile LocalDateTime lastMessageTime;
    private final AtomicLong receivedCount = new AtomicLong(0);

    @PostConstruct
    public void start() {
        if (!properties.isEnabled()) {
            log.info("MES MQTT v5 设备采集未启用 (mes.mqtt.enabled=false)，可使用模拟遥测接口进行调试");
            return;
        }
        try {
            client = new MqttAsyncClient(properties.getBrokerUrl(), properties.getClientId(), new MemoryPersistence());
            client.setCallback(new MqttCallback() {
                @Override
                public void disconnected(MqttDisconnectResponse disconnectResponse) {
                    connected = false;
                    log.warn("MES MQTT 连接断开: {}", disconnectResponse.getReasonString());
                }

                @Override
                public void mqttErrorOccurred(MqttException exception) {
                    lastError = exception.getMessage();
                    log.error("MES MQTT 异常", exception);
                }

                @Override
                public void messageArrived(String topic, MqttMessage message) {
                    handleMessage(topic, new String(message.getPayload(), StandardCharsets.UTF_8));
                }

                @Override
                public void deliveryComplete(IMqttToken token) {}

                @Override
                public void connectComplete(boolean reconnect, String serverURI) {
                    connected = true;
                    lastError = "";
                    log.info("MES MQTT v5 已连接 ({}): {}", reconnect ? "重连" : "首次", serverURI);
                    try {
                        client.subscribe(properties.getTopic(), 1);
                    } catch (MqttException e) {
                        lastError = e.getMessage();
                        log.error("MES MQTT 订阅主题失败: {}", properties.getTopic(), e);
                    }
                }

                @Override
                public void authPacketArrived(int reasonCode, MqttProperties props) {}
            });

            MqttConnectionOptions options = new MqttConnectionOptions();
            options.setAutomaticReconnect(true);
            options.setCleanStart(true);
            options.setConnectionTimeout(10);
            if (StrUtil.isNotBlank(properties.getUsername())) {
                options.setUserName(properties.getUsername());
            }
            if (StrUtil.isNotBlank(properties.getPassword())) {
                options.setPassword(properties.getPassword().getBytes(StandardCharsets.UTF_8));
            }
            client.connect(options);
        } catch (Exception e) {
            lastError = e.getMessage();
            log.warn("MES MQTT v5 初始化连接失败（不影响主服务运行）: {}", e.getMessage());
        }
    }

    private void handleMessage(String topic, String payload) {
        try {
            JSONObject obj = JSON.parseObject(payload);
            if (obj == null) return;
            String equipmentCode = obj.getString("equipmentCode");
            if (StrUtil.isBlank(equipmentCode) && topic != null) {
                String[] segs = topic.split("/");
                if (segs.length >= 4) {
                    equipmentCode = segs[3];
                }
            }
            String status = obj.getString("status");
            int outputDelta = obj.getIntValue("outputDelta", 0);
            int goodDelta = obj.getIntValue("goodDelta", outputDelta);
            int downtimeDelta = obj.getIntValue("downtimeDelta", 0);
            String downtimeReason = obj.getString("downtimeReason");

            oeeService.ingestTelemetry(equipmentCode, status, outputDelta, goodDelta, downtimeDelta, downtimeReason);
            receivedCount.incrementAndGet();
            lastMessageTime = LocalDateTime.now();
        } catch (Exception e) {
            lastError = e.getMessage();
            log.warn("处理 MQTT 遥测报文失败 [{}]: {}", topic, e.getMessage());
        }
    }

    @PreDestroy
    public void stop() {
        if (client != null) {
            try {
                if (client.isConnected()) {
                    client.disconnect().waitForCompletion(3000);
                }
                client.close();
            } catch (Exception ignored) {
            }
        }
    }

    public Map<String, Object> getStatus() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("enabled", properties.isEnabled());
        map.put("connected", connected);
        map.put("brokerUrl", properties.getBrokerUrl());
        map.put("topic", properties.getTopic());
        map.put("receivedCount", receivedCount.get());
        map.put("lastMessageTime", lastMessageTime);
        map.put("lastError", lastError);
        return map;
    }
}
