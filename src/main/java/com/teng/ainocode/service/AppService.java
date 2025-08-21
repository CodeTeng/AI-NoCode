package com.teng.ainocode.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.teng.ainocode.model.dto.app.AppQueryRequest;
import com.teng.ainocode.model.entity.App;
import com.teng.ainocode.model.vo.app.AppVO;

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
}
