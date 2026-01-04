package com.teng.ainocode.model.dto.appuser;

import lombok.Data;

import java.io.Serializable;

/**
 * 创建应用团队请求
 *
 * @author ~teng~
 */
@Data
public class AppTeamCreateRequest implements Serializable {

    /**
     * 应用ID
     */
    private Long appId;

    private static final long serialVersionUID = 1L;
}
