package com.teng.ainocode.model.enums;

import cn.hutool.core.util.ObjectUtil;
import lombok.Getter;

/**
 * @description:
 * @author: ~teng~
 * @date: 2025/8/14 17:53
 */
@Getter
public enum UserRoleEnum {
    USER("用户", "user"),
    ADMIN("管理员", "admin")
    ;

    private final String text;
    private final String value;

    public static UserRoleEnum getEnumByValue(String value) {
        if (ObjectUtil.isEmpty(value)) {
            return null;
        }
        for (UserRoleEnum userRoleEnum : UserRoleEnum.values()) {
            if (userRoleEnum.value.equals(value))
                return userRoleEnum;
        }
        return null;
    }

    UserRoleEnum(String text, String value) {
        this.text = text;
        this.value = value;
    }
}
