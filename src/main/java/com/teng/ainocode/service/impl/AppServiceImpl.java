package com.teng.ainocode.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateChain;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.teng.ainocode.ai.factory.AiAppNameGeneratorServiceFactory;
import com.teng.ainocode.ai.factory.AiCodeGenTypeRoutingServiceFactory;
import com.teng.ainocode.ai.service.AiAppNameGeneratorService;
import com.teng.ainocode.ai.service.AiCodeGenTypeRoutingService;
import com.teng.ainocode.ai.model.enums.CodeGenTypeEnum;
import com.teng.ainocode.constant.AppConstant;
import com.teng.ainocode.core.builder.VueProjectBuilder;
import com.teng.ainocode.core.facade.AiCodeGeneratorFacade;
import com.teng.ainocode.core.handler.StreamHandlerExecutor;
import com.teng.ainocode.exception.BusinessException;
import com.teng.ainocode.exception.ErrorCode;
import com.teng.ainocode.exception.ThrowUtils;
import com.teng.ainocode.model.dto.app.AppAddRequest;
import com.teng.ainocode.model.dto.app.AppQueryRequest;
import com.teng.ainocode.model.entity.App;
import com.teng.ainocode.mapper.AppMapper;
import com.teng.ainocode.model.entity.User;
import com.teng.ainocode.model.enums.ChatHistoryMessageTypeEnum;
import com.teng.ainocode.model.enums.ChatHistoryStatusEnum;
import com.teng.ainocode.model.vo.app.AppVO;
import com.teng.ainocode.model.vo.user.UserVO;
import com.teng.ainocode.monitor.MonitorContext;
import com.teng.ainocode.monitor.MonitorContextHolder;
import com.teng.ainocode.service.*;
import com.teng.ainocode.utils.AppResourceCleanerUtils;
import dev.langchain4j.community.store.memory.chat.redis.RedisChatMemoryStore;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 应用 服务层实现
 *
 * @author ~teng~
 */
@Service
public class AppServiceImpl extends ServiceImpl<AppMapper, App> implements AppService {
    private static final Logger log = LoggerFactory.getLogger(AppServiceImpl.class);

    @Resource
    private UserService userService;

    @Resource
    private AppUserService appUserService;

    @Resource
    private AiCodeGeneratorFacade aiCodeGeneratorFacade;

    @Resource
    private ChatHistoryService chatHistoryService;

    @Resource
    private RedisChatMemoryStore redisChatMemoryStore;

    @Resource
    private StreamHandlerExecutor streamHandlerExecutor;

    @Resource
    private VueProjectBuilder vueProjectBuilder;

    @Resource
    private ScreenshotService screenshotService;

    @Resource
    private AiCodeGenTypeRoutingServiceFactory aiCodeGenTypeRoutingServiceFactory;

    @Resource
    private AiAppNameGeneratorServiceFactory aiAppNameGeneratorServiceFactory;

    @Resource(name = "aiTaskExecutor")
    private ThreadPoolExecutor aiTaskExecutor;

    @Override
    public AppVO getAppVO(App app) {
        if (app == null) {
            return null;
        }
        AppVO appVO = new AppVO();
        BeanUtil.copyProperties(app, appVO);
        // 关联查询用户信息
        Long userId = app.getUserId();
        if (userId != null) {
            User user = userService.getById(userId);
            UserVO userVO = userService.getUserVO(user);
            appVO.setUser(userVO);
        }
        return appVO;
    }

    @Override
    public QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest) {
        if (appQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }
        Long id = appQueryRequest.getId();
        String appName = appQueryRequest.getAppName();
        String cover = appQueryRequest.getCover();
        String initPrompt = appQueryRequest.getInitPrompt();
        String codeGenType = appQueryRequest.getCodeGenType();
        String deployKey = appQueryRequest.getDeployKey();
        Integer priority = appQueryRequest.getPriority();
        Integer turnCount = appQueryRequest.getTurnCount();
        Long userId = appQueryRequest.getUserId();
        Integer isPublic = appQueryRequest.getIsPublic();
        Integer isTeam = appQueryRequest.getIsTeam();
        String sortField = appQueryRequest.getSortField();
        String sortOrder = appQueryRequest.getSortOrder();
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq(App::getId, id, id != null)
                .like(App::getAppName, appName, StringUtils.isNotBlank(appName))
                .like(App::getCover, cover, StringUtils.isNotBlank(cover))
                .like(App::getInitPrompt, initPrompt, StringUtils.isNotBlank(initPrompt))
                .eq(App::getCodeGenType, codeGenType, StringUtils.isNotBlank(codeGenType))
                .eq(App::getDeployKey, deployKey, StringUtils.isNotBlank(deployKey))
                .eq(App::getPriority, priority, priority != null)
                .eq(App::getTurnCount, turnCount, turnCount != null)
                .eq(App::getUserId, userId, userId != null)
                .eq(App::getIsPublic, isPublic, isPublic != null)
                .eq(App::getIsTeam, isTeam, isTeam != null);
        if (StrUtil.isNotBlank(sortField)) {
            queryWrapper.orderBy(sortField, "ascend".equals(sortOrder));
        } else {
            // 默认按创建时间倒序
            queryWrapper.orderBy(App::getCreateTime, false);
        }
        return queryWrapper;
    }

    @Override
    public List<AppVO> getAppVOList(List<App> appList) {
        if (CollUtil.isEmpty(appList)) {
            return new ArrayList<>();
        }
        // 批量获取用户信息，避免 N+1 查询问题
        Set<Long> userIds = appList.stream().map(App::getUserId).collect(Collectors.toSet());
        Map<Long, UserVO> userVOMap = userService.listByIds(userIds).stream().collect(Collectors.toMap(User::getId, userService::getUserVO));
        return appList.stream().map(app -> {
            AppVO appVO = getAppVO(app);
            UserVO userVO = userVOMap.get(app.getUserId());
            appVO.setUser(userVO);
            return appVO;
        }).collect(Collectors.toList());
    }

    @Override
    public Flux<String> chatToGenCode(Long appId, String message, List<String> image, User loginUser) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用ID不能为空");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "请先登录");
        ThrowUtils.throwIf(StringUtils.isBlank(message), ErrorCode.PARAMS_ERROR, "用户消息不能为空");

        App app = this.getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.PARAMS_ERROR, "应用不存在");
        // 验证用户是否有权限访问该应用
        // 个人应用：只有创建者可以访问
        // 团队应用：创建者和团队成员都可以访问
        if (!appUserService.hasAppPermission(appId, loginUser.getId()) && !userService.isAdmin(loginUser)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限访问该应用");
        }

        String codeGenType = app.getCodeGenType();
        CodeGenTypeEnum codeGenTypeEnum = CodeGenTypeEnum.getEnumByValue(codeGenType);
        ThrowUtils.throwIf(codeGenTypeEnum == null, ErrorCode.PARAMS_ERROR, "不支持的代码生成类型");

        // 构建包含图片的完整消息
        String fullMessage = buildMessageWithImages(message, image);

        // 添加用户消息到对话历史
        chatHistoryService.addChatMessage(appId, message, ChatHistoryMessageTypeEnum.USER.getValue(), loginUser.getId(), ChatHistoryStatusEnum.NORMAL.getValue(), image);

        // 设置监控上下文
        MonitorContextHolder.setContext(
                MonitorContext.builder()
                        .userId(loginUser.getId().toString())
                        .appId(appId.toString())
                        .build()
        );
        // 生成流式代码
        Flux<String> codeStream = aiCodeGeneratorFacade.generateAndSaveCodeStream(fullMessage, codeGenTypeEnum, appId, loginUser.getId());
        // 收集 AI 响应内容并在完成后记录到对话历史
        return streamHandlerExecutor.doExecute(codeStream, appId, loginUser, codeGenTypeEnum)
                .doFinally(signalType -> {
                    // 流结束时清理
                    MonitorContextHolder.clearContext();
                });
    }

    private String buildMessageWithImages(String message, List<String> images) {
        if (CollUtil.isEmpty(images)) {
            return message;
        }

        StringBuilder fullMessage = new StringBuilder(message);

        // 添加图片信息到消息中
        for (String image : images) {
            if (StrUtil.isNotBlank(image)) {
                fullMessage.append("\n\n图片: ").append(image);
            }
        }

        return fullMessage.toString();
    }

    @Override
    public String deployApp(Long appId, User loginUser) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用ID不能为空");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "请先登录");
        App app = this.getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        // 个人应用：只有创建者可以部署
        // 团队应用：创建者和团队成员都可以部署
        if (!appUserService.hasAppPermission(appId, loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限部署该应用");
        }
        // 检查是否已有 deployKey
        String deployKey = app.getDeployKey();
        if (StringUtils.isBlank(deployKey)) {
            // 这里重复的概率非常低 62*62 ...
            deployKey = RandomUtil.randomString(6);
        }
        // 获取代码生成类型，构建源目录路径
        String codeGenType = app.getCodeGenType();
        String sourceDirName = codeGenType + "_" + appId;
        String sourceDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + sourceDirName;
        // 检查源目录是否存在
        File sourceDir = new File(sourceDirPath);
        if (!sourceDir.exists() || !sourceDir.isDirectory()) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "应用代码不存在，应先生成代码");
        }
        // VUE 项目特殊处理：执行构建
        if (CodeGenTypeEnum.VUE_PROJECT.getValue().equals(codeGenType)) {
            boolean buildSuccess = vueProjectBuilder.buildProject(sourceDirPath);
            ThrowUtils.throwIf(!buildSuccess, ErrorCode.SYSTEM_ERROR, "Vue 项目构建失败，请检查代码和依赖");
            // 检查 dist 目录是否存在
            File distDir = new File(sourceDirPath, "dist");
            ThrowUtils.throwIf(!distDir.exists(), ErrorCode.SYSTEM_ERROR, "Vue 项目构建完成但未生成 dist 目录");
            // 将 dist 目录作为部署源
            sourceDir = distDir;
            log.info("Vue 项目构建成功，将部署 dist 目录：{}", distDir.getAbsolutePath());
        }

        // 复制文件到部署目录
        String deployDirPath = AppConstant.CODE_DEPLOY_ROOT_DIR + File.separator + deployKey;
        try {
            FileUtil.copyContent(sourceDir, new File(deployDirPath), true);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "部署失败：" + e.getMessage());
        }
        App updateApp = new App();
        updateApp.setId(appId);
        updateApp.setDeployKey(deployKey);
        updateApp.setDeployedTime(LocalDateTime.now());
        boolean updateResult = this.updateById(updateApp);
        ThrowUtils.throwIf(!updateResult, ErrorCode.SYSTEM_ERROR, "更新应用部署信息失败");
        String appDeployUrl = String.format("%s/%s/", AppConstant.CODE_DEPLOY_HOST, deployKey);
        // 异步生成截图并更新应用封面
        generateAppScreenshotAsync(appId, appDeployUrl);
        return appDeployUrl;
    }

    private void generateAppScreenshotAsync(Long appId, String appDeployUrl) {
        Thread.startVirtualThread(() -> {
            String screenshotUrl = screenshotService.generateAndUploadScreenshot(appDeployUrl);
            App updateApp = new App();
            updateApp.setId(appId);
            updateApp.setCover(screenshotUrl);
            boolean updated = this.updateById(updateApp);
            ThrowUtils.throwIf(!updated, ErrorCode.SYSTEM_ERROR, "更新应用封面失败");
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteApp(App app) {
        if (ObjectUtil.isNull(app)) {
            log.error("deleteApp: app is null");
            return false;
        }

        Long id = app.getId();
        if (ObjectUtil.isNull(id) || id <= 0) {
            log.error("deleteApp: appId is invalid");
            return false;
        }

        // 删除关联的对话历史
        boolean chatHistoryDeleted = chatHistoryService.deleteByAppId(id);
        log.info("删除应用 {} 的聊天记录，结果：{}", id, chatHistoryDeleted);

        // 删除应用团队成员关系
        boolean teamMembersDeleted = appUserService.removeAllUsersFromApp(id);
        log.info("删除应用 {} 的团队成员，结果：{}", id, teamMembersDeleted);

        // 删除应用
        boolean appDeleted = this.removeById(id);
        log.info("删除应用 {}，结果：{}", id, appDeleted);

        // 删除 Redis 中的缓存
        redisChatMemoryStore.deleteMessages(id);

        // 异步删除应用创建和部署的代码
        AppResourceCleanerUtils.cleanupAppResourcesAsync(app);
        return appDeleted;
    }

    @Override
    public void incrementAppTurnCount(Long appId) {
        // 应用的对话轮数增加1
        UpdateChain.of(App.class)
                .setRaw(App::getTurnCount, "turnCount + 1")
                .where(App::getId).eq(appId)
                .update();
    }

    @Override
    public Long createApp(AppAddRequest appAddRequest, User loginUser) {
        // 参数校验
        String initPrompt = appAddRequest.getInitPrompt();
        ThrowUtils.throwIf(StringUtils.isBlank(initPrompt), ErrorCode.PARAMS_ERROR, "初始化 prompt 不能为空");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "请先登录");
        // 构造入库对象
        App app = new App();
        BeanUtil.copyProperties(appAddRequest, app);
        app.setUserId(loginUser.getId());
        // 使用 AI 智能选择代码生成类型（多例模式）
        AiCodeGenTypeRoutingService aiCodeGenTypeRoutingService = aiCodeGenTypeRoutingServiceFactory.createAiCodeGenTypeRoutingService();
        AiAppNameGeneratorService aiAppNameGeneratorService = aiAppNameGeneratorServiceFactory.createAiAppNameGeneratorService();
        // 异步执行 AI 任务
        CompletableFuture<String> appNameFuture = CompletableFuture.supplyAsync(
                () -> aiAppNameGeneratorService.generateAppName(initPrompt), aiTaskExecutor);
        CompletableFuture<CodeGenTypeEnum> codeGenTypeFuture = CompletableFuture.supplyAsync(
                () -> aiCodeGenTypeRoutingService.routeCodeGenType(initPrompt), aiTaskExecutor);
        CompletableFuture<Void> allTasksFuture = CompletableFuture.allOf(appNameFuture, codeGenTypeFuture);

        try {
            allTasksFuture.get(5L, TimeUnit.SECONDS);

            // 获取异步任务结果
            String generatedAppName = appNameFuture.get();
            CodeGenTypeEnum selectedCodeGenType = codeGenTypeFuture.get();
            app.setAppName(generatedAppName);
            app.setCodeGenType(selectedCodeGenType.getValue());

            // 插入数据库
            boolean result = this.save(app);
            ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
            log.info("应用创建成功，ID: {}, 类型: {}", app.getId(), selectedCodeGenType.getValue());
            return app.getId();
        } catch (Exception e) {
            log.error("创建 APP 异常", e);
            app.setAppName("未命名应用");
            app.setCodeGenType(CodeGenTypeEnum.HTML.getValue());
            boolean result = this.save(app);
            ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
            log.info("应用创建成功，ID: {}, 类型: {}", app.getId(), CodeGenTypeEnum.HTML.getValue());
            return app.getId();
        }
    }
}
