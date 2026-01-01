package com.teng.ainocode.ai.service;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.service.SystemMessage;

import java.util.List;

/**
 * @description: AI 总结服务
 * @author: ~teng~
 * @date: 2025/8/23 17:43
 */
public interface AiSummaryService {
    /**
     * AI 总结
     *
     * @param messages 消息列表
     * @return 总结结果
     */
    @SystemMessage(fromResource = "prompt/code-summary-prompt.txt")
    List<ChatMessage> aiSummaryContextChat(String messages);
}
