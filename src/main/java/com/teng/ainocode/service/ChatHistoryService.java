package com.teng.ainocode.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.teng.ainocode.model.dto.chathistory.ChatHistoryQueryRequest;
import com.teng.ainocode.model.entity.ChatHistory;
import com.teng.ainocode.model.entity.User;
import com.teng.ainocode.model.vo.chathistory.ChatHistoryVO;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 对话历史 服务层。
 *
 * @author ~teng~
 */
public interface ChatHistoryService extends IService<ChatHistory> {
    /**
     * 添加对话历史
     *
     * @param appId       应用 id
     * @param message     消息
     * @param messageType 消息类型
     * @param userId      用户 id
     * @param status      状态
     * @param image       图片 URL 列表（可选，多模态支持）
     * @return 是否成功
     */
    boolean addChatMessage(Long appId, String message, String messageType, Long userId, Integer status, List<String> image);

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

    /**
     * 更新聊天记录状态
     *
     * @param appId  应用ID
     * @param user 用户
     * @param status 状态值
     * @return 是否成功
     */
    boolean updateChatHistoryStatusAndMessage(Long appId, User user, Integer status);

    /**
     * 分页查询某 APP 的对话记录（返回VO）
     *
     * @param appId           应用 id
     * @param pageSize        每页大小
     * @param lastCreateTime  上次查询的最后创建时间（基于时间游标翻页）
     * @param loginUser  当前登录用户
     * @return 对话历史视图分页
     */
    Page<ChatHistoryVO> listAppChatHistoryVOByPage(Long appId, int pageSize, LocalDateTime lastCreateTime, User loginUser);

    /**
     * 管理员分页查询所有对话历史（返回VO）
     *
     * @param chatHistoryQueryRequest 查询请求
     * @return 对话历史分页
     */
    Page<ChatHistoryVO> listAllChatHistoryByPageForAdmin(ChatHistoryQueryRequest chatHistoryQueryRequest);
}
