package com.teng.ainocode.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.teng.ainocode.constant.ThumbConstant;
import com.teng.ainocode.mapper.ThumbMapper;
import com.teng.ainocode.model.entity.App;
import com.teng.ainocode.model.entity.Thumb;
import com.teng.ainocode.model.vo.thumb.AppThumbVO;
import com.teng.ainocode.service.AppService;
import com.teng.ainocode.service.ThumbService;
import com.teng.ainocode.utils.RedisKeyUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @description:
 * @author: ~teng~
 * @date: 2026/1/4 18:08
 */
@Slf4j
@Service("thumbService")
public class ThumbServiceImpl extends ServiceImpl<ThumbMapper, Thumb> implements ThumbService {
    @Resource
    @Lazy
    private AppService appService;

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public List<AppThumbVO> appThumbList() {
        Set<ZSetOperations.TypedTuple<Object>> set = redisTemplate.opsForZSet().reverseRangeWithScores(ThumbConstant.RANK_KEY, 0, 7);
        Set<Long> appIdSet = set.stream().map(tuple -> (Long) tuple.getValue()).collect(Collectors.toSet());
        if (CollUtil.isEmpty(appIdSet)) {
            return new ArrayList<>();
        }
        Map<Long, App> appMap = appService.listByIds(appIdSet).stream().collect(Collectors.toMap(App::getId, Function.identity()));
        return set.stream()
                .map(tuple -> {
                    Long appId = (Long) tuple.getValue();
                    Double score = tuple.getScore();
                    App app = appMap.getOrDefault(appId, null);
                    if (app == null) {
                        return null;
                    }
                    AppThumbVO appThumbVO = new AppThumbVO();
                    appThumbVO.setId(app.getId());
                    appThumbVO.setAppName(app.getAppName());
                    appThumbVO.setThumbCount(score.intValue());
                    return appThumbVO;
                })
                .filter(Objects::nonNull)
                .toList();
    }

    @Override
    @Transactional
    public boolean likeApp(Long appId, Long userId) {
        if (isUserLikedApp(appId, userId)) {
            return false;
        }
        // 只记录到 Redis，由定时任务异步落库，避免与定时任务批量插入冲突
        recordThumbToRedis(userId, appId, 1);
        saveUserThumb(userId, appId);
        return true;
    }

    /**
     * 保存用户点赞记录到缓存
     *
     * @param userId 用户ID
     * @param appId  应用ID
     */
    private void saveUserThumb(Long userId, Long appId) {
        String userThumbKey = ThumbConstant.USER_THUMB_KEY_PREFIX + userId;
        String appIdStr = appId.toString();
        // 先存入 Redis（使用标志位 1L）
        redisTemplate.opsForHash().put(userThumbKey, appIdStr, 1L);
        // 排行榜处理
        redisTemplate.opsForZSet().incrementScore(ThumbConstant.RANK_KEY, appId, 1);
    }


    @Override
    @Transactional
    public boolean unlikeApp(Long appId, Long userId) {
        if (!isUserLikedApp(appId, userId)) {
            return false;
        }
        // 只记录到 Redis，由定时任务异步落库
        recordThumbToRedis(userId, appId, -1);
        // 移除热点缓存中的用户点赞记录
        removeUserThumb(userId, appId);
        return true;
    }

    /**
     * 删除用户点赞记录从缓存
     *
     * @param userId 用户ID
     * @param appId  应用ID
     */
    private void removeUserThumb(Long userId, Long appId) {
        String userThumbKey = ThumbConstant.USER_THUMB_KEY_PREFIX + userId;
        String appIdStr = appId.toString();
        // 从 Redis 删除点赞记录
        redisTemplate.opsForHash().delete(userThumbKey, appIdStr);
        // 排行榜处理
        redisTemplate.opsForZSet().incrementScore(ThumbConstant.RANK_KEY, appId, -1);
    }

    @Override
    public boolean isUserLikedApp(Long appId, Long userId) {
        String appIdStr = appId.toString();
        String userThumbKey = ThumbConstant.USER_THUMB_KEY_PREFIX + userId;
        // 查 Redis
        Boolean existInRedis = redisTemplate.opsForHash().hasKey(userThumbKey, appIdStr);
        return Boolean.TRUE.equals(existInRedis);
    }

    @Override
    public Map<Long, Boolean> isUserLikedAppList(List<Long> appIdList, Long userId) {
        if (CollUtil.isEmpty(appIdList)) {
            return new HashMap<>();
        }

        String userThumbKey = ThumbConstant.USER_THUMB_KEY_PREFIX + userId;
        Map<Long, Boolean> result = new HashMap<>();

        // 批量检查 Redis 中是否存在这些应用的点赞记录
        for (Long appId : appIdList) {
            String appIdStr = appId.toString();
            Boolean existInRedis = redisTemplate.opsForHash().hasKey(userThumbKey, appIdStr);
            result.put(appId, Boolean.TRUE.equals(existInRedis));
        }
        return result;
    }

    /**
     * 记录点赞操作到 Redis 临时数据中
     * 由定时任务 SyncThumb2DBJob 统一同步到数据库
     *
     * @param userId 用户ID
     * @param appId  应用ID
     * @param delta  点赞数变化量（1表示点赞，-1表示取消点赞）
     */
    private void recordThumbToRedis(Long userId, Long appId, int delta) {
        try {
            // 获取当前时间，按10秒为一个时间段
            LocalDateTime now = LocalDateTime.now();
            String timeKey = now.format(DateTimeFormatter.ofPattern("HH:mm:")) + (now.getSecond() / 10) * 10;

            // 构造 Redis 临时数据 key
            String tempThumbKey = RedisKeyUtils.getTempThumbKey(timeKey);
            String userIdAppId = userId + ":" + appId;

            // 记录到 Redis 临时数据中
            redisTemplate.opsForHash().put(tempThumbKey, userIdAppId, delta);
            log.debug("记录点赞操作到 Redis 临时数据，userId: {}, appId: {}, delta: {}, timeKey: {}", userId, appId, delta, timeKey);
        } catch (Exception e) {
            log.error("记录点赞操作到 Redis 临时数据失败，userId: {}, appId: {}, delta: {}", userId, appId, delta, e);
        }
    }
}
