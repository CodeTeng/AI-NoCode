package com.teng.ainocode.model.dto.app;

import lombok.Data;

import java.io.Serializable;

/**
 * 应用更新请求
 */
@Data
public class AppUpdateRequest implements Serializable {

    /**
     * id
     */
    private Long id;

    /**
     * 应用名称
     */
    private String appName;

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



