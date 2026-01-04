package com.teng.ainocode.model.dto.appuser;

import com.teng.ainocode.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 应用团队成员查询请求
 *
 * @author ~teng~
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppTeamMemberQueryRequest extends PageRequest implements Serializable {

    /**
     * 应用ID
     */
    private Long appId;

    private static final long serialVersionUID = 1L;
}
