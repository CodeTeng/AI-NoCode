package com.teng.ainocode.core.handler;

import com.teng.ainocode.exception.BusinessException;
import com.teng.ainocode.exception.ErrorCode;
import com.teng.ainocode.model.entity.User;
import com.teng.ainocode.model.enums.ChatHistoryMessageTypeEnum;
import com.teng.ainocode.service.AppService;
import com.teng.ainocode.service.ChatHistoryService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 简单文本流处理器
 * 处理 HTML 和 MULTI_FILE 类型的流式响应
 */
@Component
@Slf4j
public class SimpleTextStreamHandler {
    @Resource
    private ChatHistoryService chatHistoryService;

    @Resource
    @Lazy
    private AppService appService;

    /**
     * 处理传统流（HTML, MULTI_FILE）
     * 直接收集完整的文本响应
     *
     * @param originFlux         原始流
     * @param appId              应用ID
     * @param loginUser          登录用户
     * @return 处理后的流
     */
    public Flux<String> handle(Flux<String> originFlux, long appId, User loginUser) {
        StringBuilder aiResponseBuilder = new StringBuilder();
        AtomicBoolean isCancelled = new AtomicBoolean(false);
        return originFlux
                .map(chunk -> {
                    // 检查是否已被取消，如果取消则终止流
                    if (isCancelled.get()) {
                        throw new BusinessException(ErrorCode.OPERATION_ERROR, "生成已被终止");
                    }
                    // 收集AI响应内容
                    aiResponseBuilder.append(chunk);
                    return chunk;
                })
                .doOnCancel(() -> {
                    isCancelled.set(true);
                    String cancelledMessage = !aiResponseBuilder.isEmpty()
                            ? aiResponseBuilder + "\n生成已被用户中断"
                            : "生成已被用户取消";

                    chatHistoryService.addChatMessage(
                            appId,
                            cancelledMessage,
                            ChatHistoryMessageTypeEnum.AI.getValue(),
                            loginUser.getId()
                    );
                    appService.incrementAppTurnCount(appId);
                })
                .doOnComplete(() -> {
                    // 流式响应完成后，添加AI消息到对话历史
                    String aiResponse = aiResponseBuilder.toString();
                    if (StringUtils.isNotBlank(aiResponse)) {
                        chatHistoryService.addChatMessage(appId, aiResponse, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());
                    }
                    appService.incrementAppTurnCount(appId);
                })
                .doOnError(error -> {
                    // 只有非取消的错误才记录为失败
                    if (!isCancelled.get()) {
                        // 如果AI回复失败，也要记录错误信息
                        String errorMessage = "AI回复失败：" + error.getMessage();
                        chatHistoryService.addChatMessage(appId, errorMessage, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());
                        appService.incrementAppTurnCount(appId);
                    }
                });
    }
}
