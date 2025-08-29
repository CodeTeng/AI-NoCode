package com.teng.ainocode;

import com.teng.ainocode.ai.AiCodeGeneratorService;
import com.teng.ainocode.ai.AiCodeGeneratorServiceFactory;
import com.teng.ainocode.ai.model.HtmlCodeResult;
import com.teng.ainocode.ai.model.MultiFileCodeResult;
import com.teng.ainocode.ai.model.enums.CodeGenTypeEnum;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.tool.BeforeToolExecution;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class AiNoCodeApplicationTests {
    @Resource
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    private AiCodeGeneratorService aiCodeGeneratorService;

    @BeforeEach
    void before() {
        aiCodeGeneratorService = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(0L, CodeGenTypeEnum.MULTI_FILE);
    }

    @Test
    void generate() {
        TokenStream tokenStream = aiCodeGeneratorService.generateVueProjectCodeStream(1L, "任务记录网站");
        tokenStream
                .onPartialResponse(System.out::println)
                .onPartialThinking(System.out::println)
                .onRetrieved(System.out::println)
                .onIntermediateResponse(System.out::println)
                // This will be invoked right before a tool is executed. BeforeToolExecution contains ToolExecutionRequest (e.g. tool name, tool arguments, etc.)
                .beforeToolExecution(System.out::println)
                // This will be invoked right after a tool is executed. ToolExecution contains ToolExecutionRequest and tool execution result.
                .onToolExecuted(System.out::println)
                .onCompleteResponse(System.out::println)
                .onError(Throwable::printStackTrace)
                .start();
    }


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

    @Test
    void testChatMemory() {
        HtmlCodeResult result = aiCodeGeneratorService.generateHtmlCodeWithChatMemory(1, "做个木子Teng的工具网站，总代码量不超过 20 行");
        Assertions.assertNotNull(result);
        result = aiCodeGeneratorService.generateHtmlCodeWithChatMemory(1, "不要生成网站，告诉我你刚刚做了什么？");
        Assertions.assertNotNull(result);
        result = aiCodeGeneratorService.generateHtmlCodeWithChatMemory(2, "做个木子Teng的工具网站，总代码量不超过 20 行");
        Assertions.assertNotNull(result);
        result = aiCodeGeneratorService.generateHtmlCodeWithChatMemory(2, "不要生成网站，告诉我你刚刚做了什么？");
        Assertions.assertNotNull(result);
    }

}
