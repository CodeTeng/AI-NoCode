package com.teng.ainocode.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.teng.ainocode.constant.UserConstant;
import com.teng.ainocode.exception.ErrorCode;
import com.teng.ainocode.exception.ThrowUtils;
import com.teng.ainocode.mapper.AppMapper;
import com.teng.ainocode.model.dto.chathistory.ChatHistoryQueryRequest;
import com.teng.ainocode.model.entity.App;
import com.teng.ainocode.model.entity.ChatHistory;
import com.teng.ainocode.mapper.ChatHistoryMapper;
import com.teng.ainocode.model.entity.User;
import com.teng.ainocode.model.enums.ChatHistoryMessageTypeEnum;
import com.teng.ainocode.model.enums.ChatHistoryStatusEnum;
import com.teng.ainocode.model.enums.ChatHistoryTypeEnum;
import com.teng.ainocode.model.vo.chathistory.ChatHistoryVO;
import com.teng.ainocode.service.AppUserService;
import com.teng.ainocode.service.ChatHistoryService;
import com.teng.ainocode.service.UserService;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

/**
 * 对话历史 服务层实现
 *
 * @author ~teng~
 */
@Service
@Slf4j
public class ChatHistoryServiceImpl extends ServiceImpl<ChatHistoryMapper, ChatHistory> implements ChatHistoryService {
    @Resource
    private AppMapper appMapper;

    @Resource
    private UserService userService;

    @Resource
    private AppUserService appUserService;

    @Override
    public Page<ChatHistoryVO> listAppChatHistoryVOByPage(Long appId, int pageSize, LocalDateTime lastCreateTime, User loginUser) {
        // 先获取原始的ChatHistory分页数据
        Page<ChatHistory> chatHistoryPage = listAppChatHistoryByPage(appId, pageSize, lastCreateTime, loginUser);

        // 转换为ChatHistoryVO
        Page<ChatHistoryVO> chatHistoryVOPage = new Page<>();
        chatHistoryVOPage.setPageNumber(chatHistoryPage.getPageNumber());
        chatHistoryVOPage.setPageSize(chatHistoryPage.getPageSize());
        chatHistoryVOPage.setTotalRow(chatHistoryPage.getTotalRow());
        chatHistoryVOPage.setTotalPage(chatHistoryPage.getTotalPage());

        if (CollUtil.isEmpty(chatHistoryPage.getRecords())) {
            chatHistoryVOPage.setRecords(new ArrayList<>());
            return chatHistoryVOPage;
        }

        Set<Long> userIdSet = chatHistoryPage.getRecords().stream().map(ChatHistory::getUserId).collect(Collectors.toSet());
        Map<Long, String> userNameMap = userService.listByIds(userIdSet).stream().collect(Collectors.toMap(User::getId, User::getUserName));
        List<ChatHistoryVO> chatHistoryVOList = chatHistoryPage.getRecords().stream()
                .map(chatHistory -> ChatHistoryVO.builder()
                        .id(chatHistory.getId())
                        .userName(userNameMap.getOrDefault(chatHistory.getUserId(), "未知用户"))
                        .message(chatHistory.getMessage())
                        .messageType(chatHistory.getMessageType())
                        .appId(chatHistory.getAppId())
                        .createTime(chatHistory.getCreateTime())
                        .updateTime(chatHistory.getUpdateTime())
                        .status(chatHistory.getStatus())
                        .type(chatHistory.getType())
                        .build())
                .toList();
        chatHistoryVOPage.setRecords(chatHistoryVOList);
        return chatHistoryVOPage;
    }

    @Override
    public Page<ChatHistoryVO> listAllChatHistoryByPageForAdmin(ChatHistoryQueryRequest chatHistoryQueryRequest) {
        int pageNo = chatHistoryQueryRequest.getPageNum();
        int pageSize = chatHistoryQueryRequest.getPageSize();
        // 查询数据
        QueryWrapper queryWrapper = this.getQueryWrapper(chatHistoryQueryRequest);
        Page<ChatHistory> chatHistoryPage = this.page(Page.of(pageNo, pageSize), queryWrapper);
        // 转换为ChatHistoryVO
        Page<ChatHistoryVO> chatHistoryVOPage = new Page<>();
        chatHistoryVOPage.setPageNumber(chatHistoryPage.getPageNumber());
        chatHistoryVOPage.setPageSize(chatHistoryPage.getPageSize());
        chatHistoryVOPage.setTotalRow(chatHistoryPage.getTotalRow());
        chatHistoryVOPage.setTotalPage(chatHistoryPage.getTotalPage());
        Set<Long> userIdSet = chatHistoryPage.getRecords().stream().map(ChatHistory::getUserId).collect(Collectors.toSet());
        Map<Long, String> userNameMap = userService.listByIds(userIdSet).stream().collect(Collectors.toMap(User::getId, User::getUserName));
        List<ChatHistoryVO> chatHistoryVOList = chatHistoryPage.getRecords().stream()
                .map(chatHistory -> ChatHistoryVO.builder()
                        .id(chatHistory.getId())
                        .userName(userNameMap.getOrDefault(chatHistory.getUserId(), "未知用户"))
                        .message(chatHistory.getMessage())
                        .messageType(chatHistory.getMessageType())
                        .appId(chatHistory.getAppId())
                        .createTime(chatHistory.getCreateTime())
                        .updateTime(chatHistory.getUpdateTime())
                        .status(chatHistory.getStatus())
                        .type(chatHistory.getType())
                        .build())
                .toList();
        chatHistoryVOPage.setRecords(chatHistoryVOList);
        return chatHistoryVOPage;
    }

    @Override
    public boolean addChatMessage(Long appId, String message, String messageType, Long userId, Integer status, List<String> image) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用ID不能为空");
        ThrowUtils.throwIf(message.length() <= 0, ErrorCode.PARAMS_ERROR, "消息内容不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(messageType), ErrorCode.PARAMS_ERROR, "消息类型不能为空");
        ThrowUtils.throwIf(userId == null || userId <= 0, ErrorCode.PARAMS_ERROR, "用户ID不能为空");
        // 验证消息类型是否有效
        ChatHistoryMessageTypeEnum messageTypeEnum = ChatHistoryMessageTypeEnum.getEnumByValue(messageType);
        ThrowUtils.throwIf(messageTypeEnum == null, ErrorCode.PARAMS_ERROR, "不支持的消息类型: " + messageType);
        // 相同消息生成唯一键,表示同一条消息
        String jsonStr = appId + message + messageType + userId + status;
        String onlyId = DigestUtil.md5Hex(jsonStr);
        List<ChatHistory> chatHistory = new ArrayList<>();
        chatHistory.add(ChatHistory.builder()
                .appId(appId)
                .message(message)
                .messageType(messageType)
                .userId(userId)
                .status(status)
                .type(ChatHistoryTypeEnum.TEXT.getValue())
                .onlyId(onlyId)
                .build());
        if (image != null && !image.isEmpty()) {
            for (String ms : image) {
                chatHistory.add(ChatHistory.builder()
                        .appId(appId)
                        .message(ms)
                        .messageType(messageType)
                        .userId(userId)
                        .status(status)
                        .onlyId(onlyId)
                        .type(ChatHistoryTypeEnum.IMAGE.getValue())
                        .build());
            }
        }

        return this.saveBatch(chatHistory);
    }

    @Override
    public boolean deleteByAppId(Long appId) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用ID不能为空");
        QueryWrapper queryWrapper = QueryWrapper.create().eq(ChatHistory::getAppId, appId);
        return this.remove(queryWrapper);
    }

    @Override
    public QueryWrapper getQueryWrapper(ChatHistoryQueryRequest chatHistoryQueryRequest) {
        QueryWrapper queryWrapper = QueryWrapper.create();
        if (chatHistoryQueryRequest == null) {
            return queryWrapper;
        }
        Long id = chatHistoryQueryRequest.getId();
        String message = chatHistoryQueryRequest.getMessage();
        String messageType = chatHistoryQueryRequest.getMessageType();
        Long appId = chatHistoryQueryRequest.getAppId();
        Long userId = chatHistoryQueryRequest.getUserId();
        LocalDateTime lastCreateTime = chatHistoryQueryRequest.getLastCreateTime();
        String sortField = chatHistoryQueryRequest.getSortField();
        String sortOrder = chatHistoryQueryRequest.getSortOrder();
        queryWrapper.eq(ChatHistory::getId, id).eq(ChatHistory::getMessageType, messageType)
                .eq(ChatHistory::getAppId, appId).eq(ChatHistory::getUserId, userId)
                .like(ChatHistory::getMessage, message);
        // 游标查询逻辑
        if (lastCreateTime != null) {
            queryWrapper.lt(ChatHistory::getCreateTime, lastCreateTime);
        }
        // 排序
        if (StringUtils.isNotBlank(sortField)) {
            queryWrapper.orderBy(sortField, "ascend".equals(sortOrder));
        } else {
            // 默认按照创建时间降序排列
            queryWrapper.orderBy(ChatHistory::getCreateTime, false);
        }
        return queryWrapper;
    }

    @Override
    public Page<ChatHistory> listAppChatHistoryByPage(Long appId, int pageSize, LocalDateTime lastCreateTime,
                                                      User loginUser) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用ID不能为空");
        ThrowUtils.throwIf(pageSize <= 0 || pageSize > 50, ErrorCode.PARAMS_ERROR, "页面大小必须在1-50之间");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
        // 验证权限：只有应用创建者和管理员可以查看 应用团队成员也可以查看
        App app = appMapper.selectOneById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        boolean isAdmin = UserConstant.ADMIN_ROLE.equals(loginUser.getUserRole());
        boolean isCreator = app.getUserId().equals(loginUser.getId());
        boolean isHasAppTeam = appUserService.hasAppPermission(appId, loginUser.getId());
        ThrowUtils.throwIf(!isAdmin && !isCreator && !isHasAppTeam, ErrorCode.NO_AUTH_ERROR, "无权查看该应用的对话历史");
        // 构建查询条件
        ChatHistoryQueryRequest queryRequest = new ChatHistoryQueryRequest();
        queryRequest.setAppId(appId);
        queryRequest.setLastCreateTime(lastCreateTime);
        QueryWrapper queryWrapper = this.getQueryWrapper(queryRequest);
        // 查询数据
        return this.page(Page.of(1, pageSize), queryWrapper);
    }

    @Override
    public int loadChatHistoryToMemory(Long appId, MessageWindowChatMemory chatMemory, int maxCount) {
        ThrowUtils.throwIf(appId == null || appId < 0, ErrorCode.PARAMS_ERROR, "应用ID不能为空");
        ThrowUtils.throwIf(chatMemory == null, ErrorCode.PARAMS_ERROR, "聊天内存不能为空");
        try {
            // 直接构造查询条件，起始点为 1 而不是 0，用于排除最新的用户消息
            QueryWrapper queryWrapper = QueryWrapper.create().eq(ChatHistory::getAppId, appId)
                    .orderBy(ChatHistory::getCreateTime, false)
                    .limit(1, maxCount);
            List<ChatHistory> historyList = this.list(queryWrapper);
            if (CollUtil.isEmpty(historyList)) {
                return 0;
            }
            // 反转 确保按时间正序（老的在前，新的在后）
            historyList = CollUtil.reverse(historyList);
            int loadedCount = 0;
            // 先清理历史缓存，防止重复加载
            chatMemory.clear();
            for (ChatHistory chatHistory : historyList) {
                if (ChatHistoryMessageTypeEnum.USER.getValue().equals(chatHistory.getMessageType())) {
                    chatMemory.add(UserMessage.from(chatHistory.getMessage()));
                    loadedCount++;
                } else if (ChatHistoryMessageTypeEnum.AI.getValue().equals(chatHistory.getMessageType())) {
                    chatMemory.add(AiMessage.from(chatHistory.getMessage()));
                    loadedCount++;
                }
            }
            log.info("成功为 appId: {} 加载了 {} 条历史对话", appId, loadedCount);
            return loadedCount;
        } catch (Exception e) {
            log.error("加载历史对话失败，appId: {}, error: {}", appId, e.getMessage(), e);
            // 加载失败不影响系统运行，只是没有历史上下文
            return 0;
        }
    }

    @Override
    public boolean updateChatHistoryStatusAndMessage(Long appId, User user, Integer status) {
        ThrowUtils.throwIf(user == null, ErrorCode.PARAMS_ERROR, "用户不能为空");
        Long userId = user.getId();
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用ID不能为空");
        ThrowUtils.throwIf(userId == null || userId <= 0, ErrorCode.PARAMS_ERROR, "用户ID不能为空");
        ThrowUtils.throwIf(status == null, ErrorCode.PARAMS_ERROR, "状态不能为空");

        try {
            // 构建更新条件：根据appId和userId更新最新的AI消息状态
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .eq(ChatHistory::getAppId, appId)
                    .eq(ChatHistory::getUserId, userId)
                    .eq(ChatHistory::getMessageType, ChatHistoryMessageTypeEnum.AI.getValue())
                    .orderBy(ChatHistory::getCreateTime, false)
                    .limit(1);

            // 更新状态
            ChatHistory updateEntity = new ChatHistory();
            updateEntity.setStatus(status);
            if (status.equals(ChatHistoryStatusEnum.USER_INTERRUPTED.getValue())) {
                updateEntity.setMessage("用户:" + user.getUserName() + "已手动停止");
            }

            boolean result = this.update(updateEntity, queryWrapper);
            log.info("更新聊天记录状态: appId={}, userId={}, status={}, result={}", appId, userId, status, result);
            return result;
        } catch (Exception e) {
            log.error("更新聊天记录状态失败: appId={}, userId={}, status={}", appId, userId, status, e);
            return false;
        }
    }
}
