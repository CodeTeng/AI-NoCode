package com.teng.ainocode.ai.tools;

import cn.hutool.core.io.FileUtil;
import cn.hutool.json.JSONObject;
import com.teng.ainocode.ai.model.enums.CodeGenTypeEnum;
import com.teng.ainocode.constant.AppConstant;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * @description: 文件复制工具 支持 AI 通过工具调用的方式复制文件
 * @author: ~teng~
 * @date: 2025/8/27 16:52
 */
@Component
@Slf4j
public class FileCopyProjectTemplateTool extends BaseTool {
    @Tool("复制Vue项目模板")
    public String copyProjectTemplate(@P("Vue项目模板目录相对路径")
                           String sourceDirRelativePath,
                           @ToolMemoryId Long appId) {
        String sourceProjectRoot = System.getProperty("user.dir") + File.separator
                + sourceDirRelativePath;
        File sourceDir = FileUtil.file(sourceProjectRoot);

        if (!sourceDir.exists() || !sourceDir.isDirectory()) {
            return "错误：文件不存在或不是文件 " + sourceDirRelativePath;
        }

        try {
            String projectDirName = CodeGenTypeEnum.VUE_PROJECT.getValue() + "_" + appId;
            Path projectRoot = Paths.get(AppConstant.CODE_OUTPUT_ROOT_DIR, projectDirName);
            Path parentDir = projectRoot.getParent();
            if (parentDir != null) {
                Files.createDirectories(parentDir);
            }
            // 使用Hutool的拷贝目录方法
            FileUtil.copyContent(sourceDir, projectRoot.toFile(), true);
            log.info("文件复制成功：{}", projectRoot.toAbsolutePath());
            return "文件复制成功：" + sourceDirRelativePath;
        } catch (Exception e) {
            String errorMessage = "文件写入失败: " + sourceDirRelativePath + ", 错误: " + e.getMessage();
            log.error(errorMessage, e);
            return errorMessage;
        }
    }

    @Override
    public String getToolName() {
        return "copyProjectTemplate";
    }

    @Override
    public String getDisplayName() {
        return "拷贝项目模板";
    }

    @Override
    public String generateToolExecutedResult(JSONObject arguments) {
        return "";
    }
}
