package com.teng.ainocode.ai.model;

import dev.langchain4j.model.output.structured.Description;
import lombok.Data;

/**
 * @description:
 * @author: ~teng~
 * @date: 2025/8/18 17:07
 */
@Data
@Description("生成 HTML 代码文件的结果")
public class HtmlCodeResult {
    @Description("HTML代码")
    private String htmlCode;

    @Description("生成代码的描述(使用中文描述)")
    private String description;
}
