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

    /**
     * 生成代码类型
     */
    private String genCodeType;

    private static final long serialVersionUID = 1L;
}


