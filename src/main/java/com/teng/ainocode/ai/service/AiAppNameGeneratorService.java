package com.teng.ainocode.ai.service;

import dev.langchain4j.service.SystemMessage;

/**
 * @description: AI 应用名称生成服务
 * @author: ~teng~
 * @date: 2025/12/31
 */
public interface AiAppNameGeneratorService {

    /**
     * 根据用户初始提示词生成应用名称
     *
     * @param initPrompt 用户初始提示词
     * @return 生成的应用名称（不超过12个字符）
     */
    @SystemMessage(fromResource = "prompt/codegen-app-name-generation-prompt.txt")
    String generateAppName(String initPrompt);
}