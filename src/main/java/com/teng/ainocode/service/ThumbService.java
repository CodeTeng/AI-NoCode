package com.teng.ainocode.service;

import com.mybatisflex.core.service.IService;
import com.teng.ainocode.model.entity.Thumb;
import com.teng.ainocode.model.vo.thumb.AppThumbVO;

import java.util.List;

/**
 * @description:
 * @author: ~teng~
 * @date: 2026/1/4 18:07
 */
public interface ThumbService extends IService<Thumb> {

    /**
     * 获取应用点赞排行榜列表
     *
     * @return 应用点赞信息列表（包含应用及其点赞数等聚合信息）
     */
    List<AppThumbVO> appThumbList();


    /**
     * 用户点赞应用
     *
     * @param appId  应用ID
     * @param userId 用户ID
     * @return 是否点赞成功
     */
    boolean likeApp(Long appId, Long userId);

    /**
     * 用户取消点赞应用
     *
     * @param appId  应用ID
     * @param userId 用户ID
     * @return 是否取消点赞成功
     */
    boolean unlikeApp(Long appId, Long userId);

    /**
     * 检查用户是否已点赞应用
     *
     * @param appId  应用ID
     * @param userId 用户ID
     * @return 是否已点赞
     */
    boolean isUserLikedApp(Long appId, Long userId);
}
