package com.teng.ainocode.model.enums;

import lombok.Getter;

/**
 * @description: 点赞类型
 * @author: ~teng~
 * @date: 2026/1/5 17:09
 */
@Getter
public enum ThumbTypeEnum {
    // 点赞
    INCR(1),
    // 取消点赞
    DECR(-1),
    // 不发生改变
    NON(0),
    ;

    private final int value;

    ThumbTypeEnum(int value) {
        this.value = value;
    }
}
