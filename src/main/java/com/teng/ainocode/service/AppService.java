package com.teng.ainocode.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.teng.ainocode.model.dto.app.AppAddRequest;
import com.teng.ainocode.model.dto.app.AppQueryRequest;
import com.teng.ainocode.model.entity.App;
import com.teng.ainocode.model.entity.User;
import com.teng.ainocode.model.vo.app.AppVO;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * 应用 服务层。
 *
 * @author ~teng~
 */
public interface AppService extends IService<App> {
    AppVO getAppVO(App app);

    QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest);

    List<AppVO> getAppVOList(List<App> appList);

    /**
     * 流式生成代码
     * @param appId 应用id
     * @param message 消息
     * @param image 图片消息
     * @param loginUser 登录用户
     * @return 流式结果
     */
    Flux<String> chatToGenCode(Long appId, String message, List<String> image, User loginUser);

    /**
     * 部署应用
     * @param appId 应用id
     * @param loginUser 登录用户
     * @return 返回路径
     */
    String deployApp(Long appId, User loginUser);

    /**
     * 删除应用
     * @param app 应用
     * @return true or false
     */
    boolean deleteApp(App app);

    /**
     * 增加应用对话轮数
     * @param appId 应用id
     */
    void incrementAppTurnCount(Long appId);

    /**
     * 创建应用
     * @param appAddRequest 请求
     * @param loginUser 当前登录用户
     * @return 应用id
     */
    Long createApp(AppAddRequest appAddRequest, User loginUser);
}
