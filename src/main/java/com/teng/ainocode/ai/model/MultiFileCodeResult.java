package com.teng.ainocode.ai.model;

import dev.langchain4j.model.output.structured.Description;
import lombok.Data;

/**
 * @description:
 * @author: ~teng~
 * @date: 2025/8/18 17:08
 */
@Data
@Description("生成多个代码文件的结果")
public class MultiFileCodeResult {
    @Description("HTML代码")
    private String htmlCode;

    @Description("CSS代码")
    private String cssCode;

    @Description("JavaScript代码")
    private String jsCode;

    @Description("生成代码的描述(使用中文描述)")
    private String description;
}
