package com.teng.ainocode;

import com.teng.ainocode.ai.AiCodeGeneratorService;
import com.teng.ainocode.ai.model.HtmlCodeResult;
import com.teng.ainocode.ai.model.MultiFileCodeResult;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class AiNoCodeApplicationTests {
    @Resource
    private AiCodeGeneratorService aiCodeGeneratorService;

    @Test
    void generateHtmlCode() {
        HtmlCodeResult htmlCodeResult = aiCodeGeneratorService.generateHtmlCode("做一个七夕节浪漫网站");
        Assertions.assertNotNull(htmlCodeResult);
    }

    @Test
    void generateMultiFileCode() {
        MultiFileCodeResult multiFileCode = aiCodeGeneratorService.generateMultiFileCode("做一个在线留言板");
        Assertions.assertNotNull(multiFileCode);
    }
}
