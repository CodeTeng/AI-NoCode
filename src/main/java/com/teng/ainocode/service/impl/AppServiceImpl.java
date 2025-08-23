package com.teng.ainocode.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.IORuntimeException;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.RandomUtil;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.teng.ainocode.ai.model.enums.CodeGenTypeEnum;
import com.teng.ainocode.constant.AppConstant;
import com.teng.ainocode.core.facade.AiCodeGeneratorFacade;
import com.teng.ainocode.exception.BusinessException;
import com.teng.ainocode.exception.ErrorCode;
import com.teng.ainocode.exception.ThrowUtils;
import com.teng.ainocode.model.dto.app.AppQueryRequest;
import com.teng.ainocode.model.entity.App;
import com.teng.ainocode.mapper.AppMapper;
import com.teng.ainocode.model.entity.User;
import com.teng.ainocode.model.enums.ChatHistoryMessageTypeEnum;
import com.teng.ainocode.model.vo.app.AppVO;
import com.teng.ainocode.model.vo.user.UserVO;
import com.teng.ainocode.service.AppService;
import com.teng.ainocode.service.ChatHistoryService;
import com.teng.ainocode.service.UserService;
import dev.langchain4j.community.store.memory.chat.redis.RedisChatMemoryStore;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * 应用 服务层实现。
 *
 * @author ~teng~
 */
@Service
public class AppServiceImpl extends ServiceImpl<AppMapper, App> implements AppService {
    private static final Logger log = LoggerFactory.getLogger(AppServiceImpl.class);
    @Resource
    private UserService userService;

    @Resource
    private AiCodeGeneratorFacade aiCodeGeneratorFacade;

    @Resource
    private ChatHistoryService chatHistoryService;

    @Resource
    private RedisChatMemoryStore redisChatMemoryStore;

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
        String sortField = appQueryRequest.getSortField();
        String sortOrder = appQueryRequest.getSortOrder();
        return QueryWrapper.create()
                .eq(App::getId, id)
                .like(App::getAppName, appName)
                .like(App::getCover, cover)
                .like(App::getInitPrompt, initPrompt)
                .eq(App::getCodeGenType, codeGenType)
                .eq(App::getDeployKey, deployKey)
                .eq(App::getPriority, priority)
                .eq(App::getTurnCount, turnCount)
                .eq(App::getUserId, userId)
                .orderBy(sortField, "ascend".equals(sortOrder));
    }

    @Override
    public List<AppVO> getAppVOList(List<App> appList) {
        if (CollUtil.isEmpty(appList)) {
            return new ArrayList<>();
        }
        // 批量获取用户信息，避免 N+1 查询问题
        Set<Long> userIds = appList.stream()
                .map(App::getUserId)
                .collect(Collectors.toSet());
        Map<Long, UserVO> userVOMap = userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, userService::getUserVO));
        return appList.stream().map(app -> {
            AppVO appVO = getAppVO(app);
            UserVO userVO = userVOMap.get(app.getUserId());
            appVO.setUser(userVO);
            return appVO;
        }).collect(Collectors.toList());
    }

    @Override
    public Flux<String> chatToGenCode(Long appId, String message, User loginUser) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用ID不能为空");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "请先登录");
        ThrowUtils.throwIf(StringUtils.isBlank(message), ErrorCode.PARAMS_ERROR, "用户消息不能为空");

        App app = this.getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.PARAMS_ERROR, "应用不存在");
        if (!loginUser.getId().equals(app.getUserId()) && !userService.isAdmin(loginUser)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限访问该应用");
        }

        String codeGenType = app.getCodeGenType();
        CodeGenTypeEnum codeGenTypeEnum = CodeGenTypeEnum.getEnumByValue(codeGenType);
        ThrowUtils.throwIf(codeGenTypeEnum == null, ErrorCode.PARAMS_ERROR, "不支持的代码生成类型");

        // 添加用户消息到对话历史
        chatHistoryService.addChatMessage(appId, message, ChatHistoryMessageTypeEnum.USER.getValue(), loginUser.getId());

        // 生成流式代码
        Flux<String> contentFlux = aiCodeGeneratorFacade.generateAndSaveCodeStream(message, codeGenTypeEnum, appId);
        StringBuilder aiResponseBuilder = new StringBuilder();
        AtomicBoolean isCancelled = new AtomicBoolean(false);
        return contentFlux
                .map(chunk -> {
                    // 检查是否已被取消，如果取消则终止流
                    if (isCancelled.get()) {
                        throw new BusinessException(ErrorCode.OPERATION_ERROR, "生成已被终止");
                    }
                    aiResponseBuilder.append(chunk);
                    return chunk;
                })
                .doOnCancel(() -> {
                    isCancelled.set(true);
                    String cancelledMessage = !aiResponseBuilder.isEmpty()
                            ? aiResponseBuilder + "\n生成已被用户中断"
                            : "生成已被用户取消";

                    chatHistoryService.addChatMessage(
                            appId,
                            cancelledMessage,
                            ChatHistoryMessageTypeEnum.AI.getValue(),
                            loginUser.getId()
                    );
                    incrementAppTurnCount(app);
                })
                .doOnComplete(() -> {
                    // 流式响应完成后，添加AI消息到对话历史
                    String aiResponse = aiResponseBuilder.toString();
                    if (StringUtils.isNotBlank(aiResponse)) {
                        chatHistoryService.addChatMessage(appId, aiResponse, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());
                    }
                    incrementAppTurnCount(app);
                })
                .doOnError(error -> {
                    // 只有非取消的错误才记录为失败
                    if (!isCancelled.get()) {
                        // 如果AI回复失败，也要记录错误信息
                        String errorMessage = "AI回复失败：" + error.getMessage();
                        chatHistoryService.addChatMessage(appId, errorMessage, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());
                        incrementAppTurnCount(app);
                    }
                });
    }

    private void incrementAppTurnCount(App app) {
        // 应用的对话轮数增加1
        App updateApp = new App();
        updateApp.setId(app.getId());
        updateApp.setTurnCount(app.getTurnCount() + 1);
        this.updateById(updateApp);
    }

    @Override
    public String deployApp(Long appId, User loginUser) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用ID不能为空");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "请先登录");
        App app = this.getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.PARAMS_ERROR, "应用不存在");
        if (!loginUser.getId().equals(app.getUserId())) {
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
        return String.format("%s/%s/", AppConstant.CODE_DEPLOY_HOST, deployKey);
    }

    @Override
    public boolean deleteApp(App app) {
        if (ObjectUtil.isNull(app)) {
            return false;
        }
        Long id = app.getId();
        if (ObjectUtil.isNull(id) || id <= 0) {
            return false;
        }
        try {
            // 删除应用创建和部署的代码
            String sourceDirName = app.getCodeGenType() + "_" + id;
            String sourceDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + sourceDirName;
            FileUtil.del(sourceDirPath);
            String deployKey = app.getDeployKey();
            if (StringUtils.isNotBlank(deployKey)) {
                String deployDirPath = AppConstant.CODE_DEPLOY_ROOT_DIR + File.separator + deployKey;
                FileUtil.del(deployDirPath);
            }

            // 删除关联的对话历史
            chatHistoryService.deleteByAppId(id);

            // 删除 Redis 中的缓存
            redisChatMemoryStore.deleteMessages(id);
        } catch (IORuntimeException e) {
            // 记录日志但是不阻止应用删除
            log.error("删除应用生成和部署的代码文件失败：{}", e.getMessage());
        } catch (Exception e) {
            log.error("删除应用关联对话历史失败：{}", e.getMessage());
        }
        return this.removeById(id);
    }

}
