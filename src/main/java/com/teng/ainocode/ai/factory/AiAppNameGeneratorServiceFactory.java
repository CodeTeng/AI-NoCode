package com.teng.ainocode.ai.factory;

import com.teng.ainocode.ai.service.AiAppNameGeneratorService;
import com.teng.ainocode.ai.service.AiCodeGenTypeRoutingService;
import com.teng.ainocode.utils.SpringContextUtils;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @description: AI 应用名称生成服务工厂
 * @author: ~teng~
 * @date: 2025/12/31
 */
@Configuration
public class AiAppNameGeneratorServiceFactory {
    public AiAppNameGeneratorService createAiAppNameGeneratorService() {
        ChatModel chatModel = SpringContextUtils.getBean("appNameGeneratorChatModelPrototype", ChatModel.class);
        return AiServices.builder(AiAppNameGeneratorService.class)
                .chatModel(chatModel)
                .build();
    }

    /**
     * 默认提供一个 Bean
     */
    @Bean
    public AiAppNameGeneratorService aiAppNameGeneratorService() {
        return createAiAppNameGeneratorService();
    }
}