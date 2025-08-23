package com.teng.ainocode.ai;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.teng.ainocode.service.ChatHistoryService;
import dev.langchain4j.community.store.memory.chat.redis.RedisChatMemoryStore;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.List;

/**
 * @description:
 * @author: ~teng~
 * @date: 2025/8/18 16:57
 */
@Slf4j
@Configuration
public class AiCodeGeneratorServiceFactory {
    @Resource
    private ChatModel chatModel;

    @Resource
    private StreamingChatModel streamingChatModel;

    @Resource
    private RedisChatMemoryStore redisChatMemoryStore;

    @Resource
    private ChatHistoryService chatHistoryService;

    @Resource
    private AiSummaryService aiSummaryService;

    /**
     * AI 服务实例缓存
     * 缓存策略:
     *       1. 最大缓存 1000 个
     *       2. 写入后 30 分钟过期
     *       3. 访问后 10 分钟过期
     */
    private final Cache<Long, AiCodeGeneratorService> serviceCache = Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(Duration.ofMinutes(30))
            .expireAfterAccess(Duration.ofMinutes(10))
            .removalListener((key, value, cause) -> log.info("AI 服务实例被移除，appId:{}, 原因:{}", key, cause))
            .build();

    /**
     * 根据 appId 获取服务（带缓存）
     */
    public AiCodeGeneratorService getAiCodeGeneratorService(long appId) {
        return serviceCache.get(appId, this::createAiCodeGeneratorService);
    }

    /**
     * 根据 appId 获取服务
     */
    public AiCodeGeneratorService createAiCodeGeneratorService(long appId) {
        log.info("为 appId:{} 创建新的 AI 服务实例", appId);
        // 根据 appId 构建独立的对话记忆
        MessageWindowChatMemory chatMemory = MessageWindowChatMemory
                .builder()
                .id(appId)
                .chatMemoryStore(redisChatMemoryStore)
                .maxMessages(50)
                .build();
        // 从数据库加载历史对话到记忆中
        int loadedCount = chatHistoryService.loadChatHistoryToMemory(appId, chatMemory, 50);
        // 针对对话次数过多的应用，利用 AI 进行智能总结过去的对话历史，节省 Token 的同时优化记忆效果
        List<ChatMessage> redisMessageList = redisChatMemoryStore.getMessages(appId);
        if (loadedCount > 49 && CollUtil.size(redisMessageList) > 30) {
            List<ChatMessage> summaryMessages = aiSummaryService.aiSummaryContextChat(JSONUtil.toJsonStr(redisMessageList));
            redisChatMemoryStore.deleteMessages(appId);
            redisChatMemoryStore.updateMessages(appId, summaryMessages);
        }
        return AiServices.builder(AiCodeGeneratorService.class)
                .chatModel(chatModel)
                .streamingChatModel(streamingChatModel)
                .chatMemory(chatMemory)
                .build();
    }

    /**
     * 默认提供一个 Bean
     */
    @Bean
    public AiCodeGeneratorService aiCodeGeneratorService() {
        return getAiCodeGeneratorService(0L);
    }
}
