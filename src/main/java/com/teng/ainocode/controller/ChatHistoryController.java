package com.teng.ainocode.controller;

import cn.hutool.json.JSONUtil;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.teng.ainocode.annotation.AuthCheck;
import com.teng.ainocode.common.BaseResponse;
import com.teng.ainocode.common.ResultUtils;
import com.teng.ainocode.constant.UserConstant;
import com.teng.ainocode.exception.ErrorCode;
import com.teng.ainocode.exception.ThrowUtils;
import com.teng.ainocode.model.dto.chathistory.ChatHistoryQueryRequest;
import com.teng.ainocode.model.entity.User;
import com.teng.ainocode.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.teng.ainocode.model.entity.ChatHistory;
import com.teng.ainocode.service.ChatHistoryService;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

/**
 * 对话历史 控制层
 *
 * @author ~teng~
 */
@RestController
@RequestMapping("/chatHistory")
public class ChatHistoryController {
    @Resource
    private ChatHistoryService chatHistoryService;

    @Resource
    private UserService userService;

    /**
     * 分页查询某个应用的对话历史（游标查询）
     *
     * @param appId          应用ID
     * @param pageSize       页面大小
     * @param lastCreateTime 最后一条记录的创建时间
     * @param request        请求
     * @return 对话历史分页
     */
    @GetMapping("/app/{appId}")
    public BaseResponse<Page<ChatHistory>> listAppChatHistory(@PathVariable("appId") Long appId,
                                                              @RequestParam(defaultValue = "10") int pageSize,
                                                              @RequestParam(required = false) LocalDateTime lastCreateTime,
                                                              HttpServletRequest request) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(pageSize <= 0, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "请先登录");
        Page<ChatHistory> result = chatHistoryService.listAppChatHistoryByPage(appId, pageSize, lastCreateTime, loginUser);
        return ResultUtils.success(result);
    }

    /**
     * 导出所有对话历史为Markdown文档
     * @param appId 应用ID
     */
    @GetMapping("/export/all")
    public ResponseEntity<byte[]> exportAllChatHistory(@RequestParam("appId") Long appId, HttpServletRequest request) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "请先登录");
        QueryWrapper queryWrapper = QueryWrapper.create()
                .select(ChatHistory::getMessage)
                .eq(ChatHistory::getAppId, appId)
                .eq(ChatHistory::getUserId, loginUser.getId());
        return getChatHistoryWithMD(queryWrapper);
    }

    /**
     * 导出指定id的历史为Markdown文档
     */
    @GetMapping("/export/{chatId}")
    public ResponseEntity<byte[]> exportOneChatHistory(@PathVariable("chatId") Long chatId, @RequestParam("appId") Long appId,
                                                       HttpServletRequest request) {
        ThrowUtils.throwIf(chatId == null || chatId <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "请先登录");
        QueryWrapper queryWrapper = QueryWrapper.create()
                .select(ChatHistory::getMessage)
                .eq(ChatHistory::getAppId, appId)
                .eq(ChatHistory::getId, chatId)
                .eq(ChatHistory::getUserId, loginUser.getId());
        return getChatHistoryWithMD(queryWrapper);
    }

    private ResponseEntity<byte[]> getChatHistoryWithMD(QueryWrapper queryWrapper) {
        List<String> messageAiList = chatHistoryService.listAs(queryWrapper, String.class);
        // 在每个字符串之间添加包含 \n 的元素
        List<String> resultList = messageAiList.stream()
                // 将每个元素转换为包含自身和换行符的流（最后一个元素除外）
                .flatMap(str -> {
                    // 检查是否是最后一个元素
                    boolean isLast = messageAiList.indexOf(str) == messageAiList.size() - 1;
                    if (isLast) {
                        return Stream.of(str);
                    } else {
                        return Stream.of(str, "<br/>");
                    }
                })
                .toList();
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.TEXT_PLAIN);
            headers.setContentDispositionFormData("attachment", "all_historyChat.md");
            return new ResponseEntity<>(JSONUtil.toJsonStr(resultList).getBytes(StandardCharsets.UTF_8), headers, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * 管理员分页查询所有对话历史
     *
     * @param chatHistoryQueryRequest 查询请求
     * @return 对话历史分页
     */
    @PostMapping("/admin/list/page/vo")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<ChatHistory>> listAllChatHistoryByPageForAdmin(@RequestBody ChatHistoryQueryRequest chatHistoryQueryRequest) {
        ThrowUtils.throwIf(chatHistoryQueryRequest == null, ErrorCode.PARAMS_ERROR);
        long pageNo = chatHistoryQueryRequest.getPageNo();
        long pageSize = chatHistoryQueryRequest.getPageSize();
        ThrowUtils.throwIf(pageNo <= 0, ErrorCode.PARAMS_ERROR);
        // 查询数据
        QueryWrapper queryWrapper = chatHistoryService.getQueryWrapper(chatHistoryQueryRequest);
        Page<ChatHistory> result = chatHistoryService.page(Page.of(pageNo, pageSize), queryWrapper);
        return ResultUtils.success(result);
    }
}
