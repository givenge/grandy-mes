package com.grandy.web.mqtt;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "mes.mqtt")
public class MesMqttProperties {

    /**
     * 是否启用 MQTT v5 实时设备遥测订阅（默认 false，配置 Broker 后可开启）
     */
    private boolean enabled = false;

    private String brokerUrl = "tcp://127.0.0.1:1883";

    private String clientId = "grandy-mes-oee-subscriber";

    private String topic = "grandy/mes/equipment/+/telemetry";

    private String username = "";

    private String password = "";
}
