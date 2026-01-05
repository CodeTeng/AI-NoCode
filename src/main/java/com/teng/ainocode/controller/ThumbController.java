package com.teng.ainocode.controller;

import com.teng.ainocode.common.BaseResponse;
import com.teng.ainocode.common.ResultUtils;
import com.teng.ainocode.exception.ErrorCode;
import com.teng.ainocode.exception.ThrowUtils;
import com.teng.ainocode.model.entity.User;
import com.teng.ainocode.model.vo.thumb.AppThumbVO;
import com.teng.ainocode.service.ThumbService;
import com.teng.ainocode.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @description: 应用点赞 控制层
 * @author: ~teng~
 * @date: 2026/1/4 16:43
 */
@Slf4j
@RestController
@RequestMapping("/thumb")
public class ThumbController {
    @Resource
    private ThumbService thumbService;

    @Resource
    private UserService userService;

    /**
     * 排行，按点赞数从高到低排序
     *
     * @return 分页结果，包含应用id、应用名称、点赞数
     */
    @GetMapping("/appThumbList")
    public BaseResponse<List<AppThumbVO>> appThumbList() {
        List<AppThumbVO> result = thumbService.appThumbList();
        return ResultUtils.success(result);
    }

    /**
     * 用户点赞应用
     *
     * @param appId   应用ID
     * @param request 请求对象
     * @return 点赞结果
     */
    @PostMapping("/like/{appId}")
    public BaseResponse<Boolean> likeApp(@PathVariable("appId") Long appId, HttpServletRequest request) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用ID无效");
        User loginUser = userService.getLoginUser(request);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "请先登录");
        boolean success = thumbService.likeApp(appId, loginUser.getId());
        return ResultUtils.success(success);
    }

    /**
     * 用户取消点赞应用
     *
     * @param appId   应用ID
     * @param request 请求对象
     * @return 取消点赞结果
     */
    @DeleteMapping("/unlike/{appId}")
    public BaseResponse<Boolean> unlikeApp(@PathVariable("appId") Long appId, HttpServletRequest request) {
        ThrowUtils.throwIf(appId == null, ErrorCode.PARAMS_ERROR, "应用ID无效");
        User loginUser = userService.getLoginUser(request);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "请先登录");
        boolean success = thumbService.unlikeApp(appId, loginUser.getId());
        return ResultUtils.success(success);
    }

    /**
     * 检查用户是否已点赞应用
     *
     * @param appId   应用ID
     * @param request 请求对象
     * @return 是否已点赞
     */
    @GetMapping("/isLiked/{appId}")
    public BaseResponse<Boolean> isUserLikedApp(@PathVariable("appId") Long appId, HttpServletRequest request) {
        ThrowUtils.throwIf(appId == null, ErrorCode.PARAMS_ERROR, "应用ID无效");
        User loginUser = userService.getLoginUser(request);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "请先登录");
        boolean isLiked = thumbService.isUserLikedApp(appId, loginUser.getId());
        return ResultUtils.success(isLiked);
    }
}
