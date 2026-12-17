package com.grandy.web.service.strategy;

import java.util.Map;

/**
 * 消息策略接口
 */
public interface MessageStrategy {
    /**
     * 是否支持该类型的消息
     * @param type 消息类型
     * @return true/false
     */
    boolean support(String type);

    /**
     * 发送消息
     * @param params 参数
     */
    void sendMessage(Map<String, Object> params);
}
