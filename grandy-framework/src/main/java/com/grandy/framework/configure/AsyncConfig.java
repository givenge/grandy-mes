package com.grandy.framework.configure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;


/**
 * 异步配置
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "taskExecutor")
    public Executor taskExecutor() {
        ThreadFactory factory = Thread.ofVirtual()
                .name("vt-async-", 0)
                .factory();
        // 创建使用虚拟线程的执行器
        return Executors.newThreadPerTaskExecutor(factory);
    }

}
