package com.teng.ainocode.core.saver;

import com.teng.ainocode.ai.model.MultiFileCodeResult;
import com.teng.ainocode.ai.model.enums.CodeGenTypeEnum;
import com.teng.ainocode.exception.BusinessException;
import com.teng.ainocode.exception.ErrorCode;
import org.apache.commons.lang3.StringUtils;

/**
 * @description:
 * @author: ~teng~
 * @date: 2025/8/18 21:28
 */
public class MultiFileCodeFileSaverTemplate extends CodeFileSaverTemplate<MultiFileCodeResult> {
    @Override
    protected CodeGenTypeEnum getCodeType() {
        return CodeGenTypeEnum.MULTI_FILE;
    }

    @Override
    protected void saveFiles(MultiFileCodeResult result, String baseDirPath) {
        writeToFile(baseDirPath, "index.html", result.getHtmlCode());
        writeToFile(baseDirPath, "style.css", result.getCssCode());
        writeToFile(baseDirPath, "script.js", result.getJsCode());
    }

    @Override
    protected void validateInput(MultiFileCodeResult result) {
        super.validateInput(result);
        if (StringUtils.isBlank(result.getHtmlCode())) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "HTML 代码内容不能为空");
        }
    }
}
