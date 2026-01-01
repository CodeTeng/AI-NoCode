package com.teng.ainocode.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 异步配置类，提供自定义线程池
 */
@Configuration
public class AsyncConfig {

    @Bean("aiTaskExecutor")
    public ThreadPoolExecutor aiTaskExecutor() {
        ThreadFactory threadFactory = new ThreadFactory() {
            private final AtomicInteger threadNumber = new AtomicInteger(1);

            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "ai-task-thread-" + threadNumber.getAndIncrement());
                t.setDaemon(false);
                return t;
            }
        };

        return new ThreadPoolExecutor(
                4, // 核心线程数
                8, // 最大线程数
                60L, // 空闲线程存活时间
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(100), // 队列大小
                threadFactory,
                new ThreadPoolExecutor.CallerRunsPolicy() // 拒绝策略
        );
    }
}