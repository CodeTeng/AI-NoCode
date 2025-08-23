package com.teng.ainocode.ai.manager;

import lombok.extern.slf4j.Slf4j;
import org.reactivestreams.Subscription;
import org.springframework.stereotype.Component;
import reactor.core.Disposable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @description: AI 生成流式管理器
 * @author: ~teng~
 * @date: 2025/8/23 21:02
 */
@Component
@Slf4j
public class AiCodeGeneratorManager {
    private final Map<Long, Subscription> codeGenMap = new ConcurrentHashMap<>();

    /**
     * 注册 AI 流式生成代码
     * @param appId 应用 id
     * @param subscription subscription
     */
    public void registerCodeGen(Long appId, Subscription subscription) {
        codeGenMap.put(appId, subscription);
    }

    /**
     * 取消 AI 流式生成代码
     * @param appId 应用 id
     * @return true or false
     */
    public boolean cancelCodeGen(Long appId) {
        Subscription subscription = codeGenMap.remove(appId);
        if (subscription != null) {
            subscription.cancel(); // 调用Subscription的cancel()中断流
            return true;
        }
        return false;
    }

    /**
     * 移除 AI 流式生成代码
     * @param appId 应用 id
     */
    public void removeCodeGen(Long appId) {
        codeGenMap.remove(appId);
    }
}
