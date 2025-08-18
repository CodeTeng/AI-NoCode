package com.teng.ainocode.core.parser;

import com.teng.ainocode.ai.model.enums.CodeGenTypeEnum;
import com.teng.ainocode.exception.BusinessException;
import com.teng.ainocode.exception.ErrorCode;

/**
 * @description: 代码解析执行器 根据代码生成类型执行相应的解析逻辑
 * @author: ~teng~
 * @date: 2025/8/18 21:13
 */
public class CodeParserExecutor {
    private static final HtmlCodeParser HTML_CODE_PARSER = new HtmlCodeParser();

    private static final MultiFileCodeParser MULTI_FILE_CODE_PARSER = new MultiFileCodeParser();

    public static Object executeParser(String codeContent, CodeGenTypeEnum codeGenTypeEnum) {
        return switch (codeGenTypeEnum) {
            case HTML -> HTML_CODE_PARSER.parseCode(codeContent);
            case MULTI_FILE -> MULTI_FILE_CODE_PARSER.parseCode(codeContent);
            default -> throw new BusinessException(ErrorCode.SYSTEM_ERROR, "不支持的代码类型：" + codeGenTypeEnum);
        };
    }
}
