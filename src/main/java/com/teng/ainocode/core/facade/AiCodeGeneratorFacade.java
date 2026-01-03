package com.teng.ainocode.core.facade;

import cn.hutool.json.JSONUtil;
import com.teng.ainocode.ai.manager.GenerationTaskManager;
import com.teng.ainocode.ai.service.AiCodeGeneratorService;
import com.teng.ainocode.ai.factory.AiCodeGeneratorServiceFactory;
import com.teng.ainocode.ai.model.HtmlCodeResult;
import com.teng.ainocode.ai.model.MultiFileCodeResult;
import com.teng.ainocode.ai.model.enums.CodeGenTypeEnum;
import com.teng.ainocode.ai.model.message.AiResponseMessage;
import com.teng.ainocode.ai.model.message.ToolExecutedMessage;
import com.teng.ainocode.ai.model.message.ToolRequestMessage;
import com.teng.ainocode.constant.AppConstant;
import com.teng.ainocode.core.builder.VueProjectBuilder;
import com.teng.ainocode.core.parser.CodeParserExecutor;
import com.teng.ainocode.core.saver.CodeFileSaverExecutor;
import com.teng.ainocode.exception.BusinessException;
import com.teng.ainocode.exception.ErrorCode;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.tool.ToolExecution;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.FluxSink;

import java.io.File;

/**
 * @description: AI 代码生成门面类 组合生成和保存功能
 * @author: ~teng~
 * @date: 2025/8/18 17:35
 */
@Service
@Slf4j
public class AiCodeGeneratorFacade {
    @Resource
    private AiCodeGeneratorServiceFactory aiCodeGeneratorServiceFactory;

    @Resource
    private VueProjectBuilder vueProjectBuilder;

    @Resource
    private GenerationTaskManager generationTaskManager;

    /**
     * 统一入口：根据类型生成并保存代码
     * @param userMessage 用户提示词
     * @param codeGenTypeEnum 生成类型
     * @param appId appId
     * @return 保存的目录
     */
    public File generateAndSaveCode(String userMessage, CodeGenTypeEnum codeGenTypeEnum, Long appId) {
        checkParams(userMessage, codeGenTypeEnum, appId);
        // 根据 appId 获取对应的 AI 服务实例
        AiCodeGeneratorService aiCodeGeneratorService = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId, codeGenTypeEnum);
        return switch (codeGenTypeEnum) {
            case HTML -> {
                HtmlCodeResult result = aiCodeGeneratorService.generateHtmlCode(userMessage);
                yield CodeFileSaverExecutor.executeSaver(result, codeGenTypeEnum, appId);
            }
            case MULTI_FILE -> {
                MultiFileCodeResult result = aiCodeGeneratorService.generateMultiFileCode(userMessage);
                yield CodeFileSaverExecutor.executeSaver(result, codeGenTypeEnum, appId);
            }
            default -> {
                String errorMessage = "不支持的生成类型：" + codeGenTypeEnum.getValue();
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, errorMessage);
            }
        };
    }

    private void checkParams(String userMessage, CodeGenTypeEnum codeGenTypeEnum, Long appId) {
        if (codeGenTypeEnum == null) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "生成类型为空");
        }
        if (appId == null || appId <= 0) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "appId为空");
        }
        if (StringUtils.isBlank(userMessage)) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "用户提示词为空");
        }
    }

    /**
     * 统一入口：根据类型生成并保存代码 (流式)
     * @param userMessage 用户提示词
     * @param codeGenTypeEnum 生成类型
     * @param appId appId
     * @return 保存的目录
     */
    public Flux<String> generateAndSaveCodeStream(String userMessage, CodeGenTypeEnum codeGenTypeEnum, Long appId, Long userId) {
        checkParams(userMessage, codeGenTypeEnum, appId);

        // 检查是否已有正在进行的任务
        if (generationTaskManager.hasActiveTask(appId)) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "该应用已有正在进行的生成任务，请等待完成或取消后再试");
        }

        // 根据 appId 获取对应的 AI 服务实例
        AiCodeGeneratorService aiCodeGeneratorService = aiCodeGeneratorServiceFactory.getAiCodeGeneratorService(appId, codeGenTypeEnum);
        return switch (codeGenTypeEnum) {
            case HTML -> {
                Flux<String> codeStream = aiCodeGeneratorService.generateHtmlCodeStream(userMessage);
                yield processCodeStream(codeStream, CodeGenTypeEnum.HTML, appId, userId);
            }
            case MULTI_FILE -> {
                Flux<String> codeStream = aiCodeGeneratorService.generateMultiFileCodeStream(userMessage);
                yield processCodeStream(codeStream, CodeGenTypeEnum.MULTI_FILE, appId, userId);
            }
            case VUE_PROJECT -> {
                TokenStream tokenStream = aiCodeGeneratorService.generateVueProjectCodeStream(appId, userMessage);
                yield processTokenStream(tokenStream, appId, userId);
            }
            default -> {
                String errorMessage = "不支持的生成类型：" + codeGenTypeEnum.getValue();
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, errorMessage);
            }
        };
    }

    /**
     * 将 TokenStream 转换为 Flux<String>，并传递工具调用信息
     *
     * @param tokenStream TokenStream 对象
     * @param appId 应用ID
     * @param userId 用户ID
     * @return Flux<String> 流式响应
     */
    private Flux<String> processTokenStream(TokenStream tokenStream, Long appId, Long userId) {
        // 部分内容收集器，用于取消时保存已生成的内容
        StringBuilder partialContentBuilder = new StringBuilder();

        return Flux.create((FluxSink<String> sink) -> {
            // 注册任务到管理器
            Disposable disposable = Flux.never().subscribe(); // 占位符，实际取消逻辑在TokenStream中

            generationTaskManager.registerTask(appId, CodeGenTypeEnum.VUE_PROJECT.getValue(), disposable, sink, userId, partialContentBuilder);

            tokenStream.onPartialResponse((String partialResponse) -> {
                        AiResponseMessage aiResponseMessage = new AiResponseMessage(partialResponse);
                        // 收集部分内容
                        partialContentBuilder.append(partialResponse);
                        sink.next(JSONUtil.toJsonStr(aiResponseMessage));
                    })
                    .onPartialToolExecutionRequest((index, toolExecutionRequest) -> {
                        ToolRequestMessage toolRequestMessage = new ToolRequestMessage(toolExecutionRequest);
                        sink.next(JSONUtil.toJsonStr(toolRequestMessage));
                    })
                    .onToolExecuted((ToolExecution toolExecution) -> {
                        ToolExecutedMessage toolExecutedMessage = new ToolExecutedMessage(toolExecution);
                        sink.next(JSONUtil.toJsonStr(toolExecutedMessage));
                    })
                    .onCompleteResponse((ChatResponse response) -> {
                        // 执行 Vue 项目构建（同步执行，确保预览时项目已就绪）
                        String projectPath = AppConstant.CODE_OUTPUT_ROOT_DIR + "/vue_project_" + appId;
                        vueProjectBuilder.buildProject(projectPath);

                        generationTaskManager.completeTask(appId);
                        sink.complete();
                    })
                    .onError((Throwable error) -> {
                        error.printStackTrace();
                        generationTaskManager.completeTask(appId);
                        sink.error(error);
                    })
                    .start();
        });
    }

    /**
     * 通用流式代码处理方法
     *
     * @param codeStream  代码流
     * @param codeGenTypeEnum 代码生成类型
     * @param appId 应用 ID
     * @param userId 用户ID
     * @return 流式响应
     */
    private Flux<String> processCodeStream(Flux<String> codeStream, CodeGenTypeEnum codeGenTypeEnum, Long appId, Long userId) {
        // 字符串拼接器，用于当流式返回所有的代码之后，再保存代码
        StringBuilder codeBuilder = new StringBuilder();
        // 部分内容收集器，用于取消时保存已生成的内容
        StringBuilder partialContentBuilder = new StringBuilder();

        return Flux.create((FluxSink<String> sink) -> {
            // 注册任务到管理器
            Disposable disposable = codeStream
                    .doOnNext(chunk -> {
                        // 实时收集代码片段
                        codeBuilder.append(chunk);
                        // 同时收集部分内容用于取消时保存
                        partialContentBuilder.append(chunk);
                        // 发送到客户端
                        sink.next(chunk);
                    })
                    .doOnComplete(() -> {
                        // 流式返回完成后，保存代码
                        try {
                            String completeCode = codeBuilder.toString();
                            // 使用执行器解析代码
                            Object parsedResult = CodeParserExecutor.executeParser(completeCode, codeGenTypeEnum);
                            // 使用执行器保存代码
                            File saveDir = CodeFileSaverExecutor.executeSaver(parsedResult, codeGenTypeEnum, appId);
                            log.info("保存成功，目录为：{}", saveDir.getAbsolutePath());
                        } catch (Exception e) {
                            log.error("保存失败: {}", e.getMessage());
                        } finally {
                            // 完成任务
                            generationTaskManager.completeTask(appId);
                            sink.complete();
                        }
                    })
                    .doOnError(error -> {
                        log.error("代码生成失败: {}", error.getMessage());
                        generationTaskManager.completeTask(appId);
                        sink.error(error);
                    })
                    .subscribe();
            // 注册任务，传递部分内容收集器
            generationTaskManager.registerTask(appId, codeGenTypeEnum.getValue(), disposable, sink, userId, partialContentBuilder);
        });
    }
}
