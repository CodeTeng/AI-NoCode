package com.teng.ainocode.constant;

/**
 * @description:
 * @author: ~teng~
 * @date: 2026/1/5 16:40
 */
public interface ThumbConstant {
    /**
     * 用户点赞 hash key
     */
    String USER_THUMB_KEY_PREFIX = "thumb:";

    /**
     * 临时 点赞记录 key
     */
    String TEMP_THUMB_KEY_PREFIX = "thumb:temp:%s";

    /**
     * 排行榜
     */
    String RANK_KEY = "app:score:rank";
}
