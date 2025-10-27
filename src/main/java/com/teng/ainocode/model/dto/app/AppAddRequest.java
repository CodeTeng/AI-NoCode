package com.teng.ainocode.model.dto.app;

import lombok.Data;

import java.io.Serializable;

/**
 * 应用新增请求
 */
@Data
public class AppAddRequest implements Serializable {
    /**
     * 初始化 Prompt
     */
    private String initPrompt;

    private static final long serialVersionUID = 1L;
}


