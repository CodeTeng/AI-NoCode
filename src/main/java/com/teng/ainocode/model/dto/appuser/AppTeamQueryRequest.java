package com.teng.ainocode.model.dto.appuser;

import com.teng.ainocode.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 应用团队查询请求
 *
 * @author ~teng~
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppTeamQueryRequest extends PageRequest implements Serializable {

    /**
     * 应用名称
     */
    private String appName;

    private static final long serialVersionUID = 1L;
}
