package com.teng.ainocode.ai.factory;

import com.teng.ainocode.ai.service.AiSummaryService;
import dev.langchain4j.community.store.memory.chat.redis.RedisChatMemoryStore;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @description:
 * @author: ~teng~
 * @date: 2025/8/23 20:31
 */
@Slf4j
@Configuration
public class AiSummaryServiceFactory {
    @Resource(name = "openAiChatModel")
    private ChatModel chatModel;

    @Resource
    private RedisChatMemoryStore redisChatMemoryStore;

    @Bean
    public AiSummaryService aiSummaryService() {
        // 根据 appId 构建独立的对话记忆
        return AiServices.builder(AiSummaryService.class)
                .chatModel(chatModel)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory
                        .builder()
                        .id(memoryId)
                        .chatMemoryStore(redisChatMemoryStore)
                        .maxMessages(50)
                        .build())
                .build();
    }
}
