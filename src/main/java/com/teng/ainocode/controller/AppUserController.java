package com.teng.ainocode.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.mybatisflex.core.paginate.Page;
import com.teng.ainocode.auth.annotation.SaSpaceCheckPermission;
import com.teng.ainocode.auth.model.AppUserPermissionConstant;
import com.teng.ainocode.common.BaseResponse;
import com.teng.ainocode.common.ResultUtils;
import com.teng.ainocode.exception.ErrorCode;
import com.teng.ainocode.exception.ThrowUtils;
import com.teng.ainocode.model.dto.appuser.*;
import com.teng.ainocode.model.entity.App;
import com.teng.ainocode.model.entity.User;
import com.teng.ainocode.model.vo.app.AppVO;
import com.teng.ainocode.model.vo.appuser.AppTeamMemberVO;
import com.teng.ainocode.service.AppService;
import com.teng.ainocode.service.AppUserService;
import com.teng.ainocode.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @description: 应用团队控制层
 * @author: ~teng~
 * @date: 2026/1/4 13:41
 */
@Slf4j
@RestController
@RequestMapping("/appUser")
public class AppUserController {
    @Resource
    private UserService userService;

    @Resource
    private AppUserService appUserService;

    @Resource
    private AppService appService;

    /**
     * 创建应用团队
     *
     * @param appTeamCreateRequest 创建团队请求
     * @return 创建结果
     */
    @PostMapping("/create")
    @SaSpaceCheckPermission(value = AppUserPermissionConstant.APP_USER_MANAGE)
    public BaseResponse<Boolean> createAppTeam(@RequestBody AppTeamCreateRequest appTeamCreateRequest) {
        ThrowUtils.throwIf(appTeamCreateRequest == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(appTeamCreateRequest.getAppId() == null || appTeamCreateRequest.getAppId() <= 0,
                ErrorCode.PARAMS_ERROR, "应用ID非法");
        User loginUser = userService.getLoginUser();
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "请先登录");
        boolean result = appUserService.createAppTeam(appTeamCreateRequest.getAppId(), loginUser.getId());
        return ResultUtils.success(result);
    }

    /**
     * 邀请用户加入应用团队
     *
     * @param appTeamInviteRequest 邀请请求
     * @return 邀请结果
     */
    @PostMapping("/invite")
    @SaSpaceCheckPermission(value = AppUserPermissionConstant.APP_USER_MANAGE)
    public BaseResponse<Boolean> inviteUserToApp(@RequestBody AppTeamInviteRequest appTeamInviteRequest) {
        ThrowUtils.throwIf(appTeamInviteRequest == null, ErrorCode.PARAMS_ERROR);
        Long appId = appTeamInviteRequest.getAppId();
        Long userId = appTeamInviteRequest.getUserId();
        ThrowUtils.throwIf(appId == null || userId == null || appId <= 0 || userId <= 0,
                ErrorCode.PARAMS_ERROR, "应用ID或用户ID非法");
        boolean result = appUserService.inviteUserToApp(appTeamInviteRequest.getAppId(), appTeamInviteRequest.getUserId());
        return ResultUtils.success(result);
    }

    /**
     * 从应用团队中移除用户
     *
     * @param appTeamRemoveRequest 移除请求
     * @return 移除结果
     */
    @PostMapping("/remove")
    @SaSpaceCheckPermission(value = AppUserPermissionConstant.APP_USER_MANAGE)
    public BaseResponse<Boolean> removeUserFromApp(@RequestBody AppTeamRemoveRequest appTeamRemoveRequest) {
        ThrowUtils.throwIf(appTeamRemoveRequest == null, ErrorCode.PARAMS_ERROR);
        Long appId = appTeamRemoveRequest.getAppId();
        Long userId = appTeamRemoveRequest.getUserId();
        ThrowUtils.throwIf(appId == null || userId == null || appId <= 0 || userId <= 0,
                ErrorCode.PARAMS_ERROR, "应用ID或用户ID非法");
        boolean result = appUserService.removeUserFromApp(appTeamRemoveRequest.getAppId(), appTeamRemoveRequest.getUserId());
        return ResultUtils.success(result);
    }

    /**
     * 获取应用团队成员列表
     *
     * @param appId 应用ID
     * @return 团队成员列表
     */
    @GetMapping("/members")
    @SaSpaceCheckPermission(value = AppUserPermissionConstant.APP_USER_MANAGE)
    public BaseResponse<List<AppTeamMemberVO>> getAppTeamMembers(@RequestParam Long appId) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用ID无效");
        List<AppTeamMemberVO> members = appUserService.getAppTeamMembers(appId);
        return ResultUtils.success(members);
    }

    /**
     * 分页获取应用团队成员
     *
     * @param appTeamMemberQueryRequest 查询请求
     * @return 分页结果
     */
    @PostMapping("/members/page")
    @SaSpaceCheckPermission(value = AppUserPermissionConstant.APP_USER_MANAGE)
    public BaseResponse<Page<AppTeamMemberVO>> getAppTeamMembersByPage(@RequestBody AppTeamMemberQueryRequest appTeamMemberQueryRequest) {
        ThrowUtils.throwIf(appTeamMemberQueryRequest == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(appTeamMemberQueryRequest.getAppId() == null || appTeamMemberQueryRequest.getAppId() <= 0,
                ErrorCode.PARAMS_ERROR, "应用ID不能为空");

        Integer pageNum = appTeamMemberQueryRequest.getPageNum();
        Integer pageSize = appTeamMemberQueryRequest.getPageSize();
        Page<AppTeamMemberVO> page = appUserService.getAppTeamMembersByPage(appTeamMemberQueryRequest.getAppId(), pageNum, pageSize);
        return ResultUtils.success(page);
    }


    /**
     * 分页查询自己有参与的团队应用列表（支持根据名称查询，每页最多 20 个）
     *
     * @param appTeamQueryRequest 查询请求
     * @return 团队应用列表
     */
    @PostMapping("/list/my")
    @SaCheckLogin
    public BaseResponse<Page<AppVO>> listMyTeamAppByPage(@RequestBody AppTeamQueryRequest appTeamQueryRequest) {
        ThrowUtils.throwIf(appTeamQueryRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser();
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "请先登录");
        // 限制每页最多20个
        Integer pageSize = Math.min(appTeamQueryRequest.getPageSize(), 20);
        appTeamQueryRequest.setPageSize(pageSize);

        Integer pageNum = appTeamQueryRequest.getPageNum();
        String appName = appTeamQueryRequest.getAppName();

        // 调用服务查询用户参与的团队应用
        Page<App> appPage = appUserService.getUserTeamAppsByPage(loginUser.getId(), appName, pageNum, pageSize);
        // 转换为AppVO
        Page<AppVO> appVOPage = new Page<>(pageNum, pageSize, appPage.getTotalRow());
        List<AppVO> appVOList = appService.getAppVOList(appPage.getRecords());
        appVOPage.setRecords(appVOList);
        return ResultUtils.success(appVOPage);
    }
}
