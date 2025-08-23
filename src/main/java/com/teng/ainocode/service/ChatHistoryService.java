package com.teng.ainocode.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.teng.ainocode.model.dto.chathistory.ChatHistoryQueryRequest;
import com.teng.ainocode.model.entity.ChatHistory;
import com.teng.ainocode.model.entity.User;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;

import java.time.LocalDateTime;

/**
 * 对话历史 服务层。
 *
 * @author ~teng~
 */
public interface ChatHistoryService extends IService<ChatHistory> {
    /**
     * 新增对话历史
     * @param appId 应用id
     * @param message 消息
     * @param messageType 消息类型
     * @param userId 用户id
     * @return true or false
     */
    boolean addChatMessage(Long appId, String message, String messageType, Long userId);

    /**
     * 删除应用对话历史
     * @param appId 应用id
     * @return true or false
     */
    boolean deleteByAppId(Long appId);

    QueryWrapper getQueryWrapper(ChatHistoryQueryRequest chatHistoryQueryRequest);

    /**
     * 游标分页查询
     * @param appId 应用id
     * @param pageSize 页面大小
     * @param lastCreateTime 最后一条记录创建的时间
     * @param loginUser 当前登录用户
     * @return 对话历史分页
     */
    Page<ChatHistory> listAppChatHistoryByPage(Long appId, int pageSize, LocalDateTime lastCreateTime, User loginUser);

    /**
     * 历史对话加载
     * @param appId 应用id
     * @param chatMemory 对话内存
     * @param maxCount 最大数量
     * @return 加载数量
     */
    int loadChatHistoryToMemory(Long appId, MessageWindowChatMemory chatMemory, int maxCount);
}
