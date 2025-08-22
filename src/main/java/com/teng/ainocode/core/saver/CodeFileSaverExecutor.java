package com.teng.ainocode.core.saver;

import com.teng.ainocode.ai.model.HtmlCodeResult;
import com.teng.ainocode.ai.model.MultiFileCodeResult;
import com.teng.ainocode.ai.model.enums.CodeGenTypeEnum;
import com.teng.ainocode.exception.BusinessException;
import com.teng.ainocode.exception.ErrorCode;

import java.io.File;

/**
 * @description: 代码文件保存器 根据代码生成类型执行相应的保存逻辑
 * @author: ~teng~
 * @date: 2025/8/18 21:30
 */
public class CodeFileSaverExecutor {
    private static final HtmlCodeFileSaverTemplate HTML_CODE_FILE_SAVER_TEMPLATE =
            new HtmlCodeFileSaverTemplate();

    private static final MultiFileCodeFileSaverTemplate MULTI_FILE_CODE_FILE_SAVER_TEMPLATE =
            new MultiFileCodeFileSaverTemplate();

    /**
     * 执行代码保存
     * @param codeResult 代码结果对象
     * @param codeGenTypeEnum 代码生成类型
     * @param appId appId
     * @return 保存的目录
     */
    public static File executeSaver(Object codeResult, CodeGenTypeEnum codeGenTypeEnum, Long appId) {
        return switch (codeGenTypeEnum) {
            case HTML -> HTML_CODE_FILE_SAVER_TEMPLATE.saveCode((HtmlCodeResult) codeResult, appId);
            case MULTI_FILE -> MULTI_FILE_CODE_FILE_SAVER_TEMPLATE.saveCode((MultiFileCodeResult) codeResult, appId);
            default -> throw new BusinessException(ErrorCode.SYSTEM_ERROR, "不支持的代码类型：" + codeGenTypeEnum);
        };
    }

}
