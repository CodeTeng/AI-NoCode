package com.teng.ainocode.model.dto.app;

import lombok.Data;

import java.io.Serializable;

/**
 * @description:
 * @author: ~teng~
 * @date: 2025/8/21 14:57
 */
@Data
public class AppAdminUpdateRequest implements Serializable {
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
     * 优先级
     */
    private Integer priority;

    /**
     * 是否公开(0否，1是)
     */
    private Integer isPublic;

    /**
     * 是否是团队应用
     */
    private Integer isTeam;

    private static final long serialVersionUID = 1L;
}

