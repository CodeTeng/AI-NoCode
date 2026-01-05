package com.teng.ainocode.utils;

import com.teng.ainocode.constant.ThumbConstant;

/**
 * @description:
 * @author: ~teng~
 * @date: 2026/1/5 17:03
 */
public class RedisKeyUtils {
    /**
     * 获取 临时点赞记录 key
     */
    public static String getTempThumbKey(String time) {
        return ThumbConstant.TEMP_THUMB_KEY_PREFIX.formatted(time);
    }

}
