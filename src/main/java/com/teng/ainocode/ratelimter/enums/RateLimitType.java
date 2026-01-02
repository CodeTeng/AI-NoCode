package com.teng.ainocode.ratelimter.enums;

/**
 * @description:
 * @author: ~teng~
 * @date: 2026/1/2 16:18
 */
public enum RateLimitType {
    /**
     * 接口级别限流
     */
    API,

    /**
     * 用户级别限流
     */
    USER,

    /**
     * IP级别限流
     */
    IP
}

