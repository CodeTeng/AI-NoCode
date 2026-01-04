package com.teng.ainocode.model.vo.appuser;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @description: 应用团队成员信息视图对象
 * @author: ~teng~
 * @date: 2026/1/4 13:44
 */
@Data
public class AppTeamMemberVO implements Serializable {

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户账号
     */
    private String userAccount;

    /**
     * 用户昵称
     */
    private String userName;

    /**
     * 用户头像
     */
    private String userAvatar;

    /**
     * 用户简介
     */
    private String userProfile;

    /**
     * 用户角色
     */
    private String userRole;

    /**
     * 加入时间
     */
    private LocalDateTime joinTime;

    /**
     * 用户角色
     */
    private String appRole;

    private static final long serialVersionUID = 1L;
}
