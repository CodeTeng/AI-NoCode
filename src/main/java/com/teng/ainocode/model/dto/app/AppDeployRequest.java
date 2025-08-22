package com.teng.ainocode.model.dto.app;

import lombok.Data;

import java.io.Serializable;

/**
 * @description:
 * @author: ~teng~
 * @date: 2025/8/22 14:57
 */
@Data
public class AppDeployRequest implements Serializable {

    /**
     * 应用 id
     */
    private Long appId;

    private static final long serialVersionUID = 1L;
}
