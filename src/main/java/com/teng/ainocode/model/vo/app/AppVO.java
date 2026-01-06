package com.teng.ainocode.model.vo.app;

import com.mybatisflex.annotation.Column;
import com.teng.ainocode.model.vo.user.UserVO;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @description:
 * @author: ~teng~
 * @date: 2025/8/21 14:46
 */
@Data
public class AppVO implements Serializable {

    /**
     * id
     */
    private Long id;

    /**
     * 应用名称
     */
    private String appName;

    /**
     * 应用封面
     */
    private String cover;

    /**
     * 应用初始化的 prompt
     */
    private String initPrompt;

    /**
     * 代码生成类型（枚举）
     */
    private String codeGenType;

    /**
     * 部署标识
     */
    private String deployKey;

    /**
     * 部署时间
     */
    private LocalDateTime deployedTime;

    /**
     * 优先级
     */
    private Integer priority;

    /**
     * 对话轮数
     */
    private Integer turnCount;

    /**
     * 是否公开(0否，1是)
     */
    private Integer isPublic;

    /**
     * 是否为团队应用(0否，1是)
     */
    private Integer isTeam;

    /**
     * 点赞数
     */
    private Integer thumbCount;

    /**
     * 创建用户id
     */
    private Long userId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 创建用户信息
     */
    private UserVO user;

    /**
     * 是否被当前用户点赞
     */
    private Boolean isThumb;

    private static final long serialVersionUID = 1L;
}

