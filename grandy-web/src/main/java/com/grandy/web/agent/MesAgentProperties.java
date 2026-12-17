package com.grandy.web.agent;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * MES AgentScope-Java 配置项
 */
@Data
@Component
@ConfigurationProperties(prefix = "mes.agent")
public class MesAgentProperties {

    private boolean enabled = true;

    private String baseUrl = "https://api.openai.com/v1";

    private String apiKey = "";

    private String modelName = "gpt-4o-mini";

    private int maxIters = 8;

    private String sessionKeyPrefix = "grandy:mes:agent:session:";

    private long actionTtlSeconds = 600;
}
