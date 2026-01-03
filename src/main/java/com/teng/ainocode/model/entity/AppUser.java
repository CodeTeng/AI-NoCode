package com.teng.ainocode.model.entity;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 空间用户关联
 * @TableName app_user
 */
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("app_user")
@Data
public class AppUser implements Serializable {
    /**
     * id
     */
    @Id(keyType = KeyType.Auto)
    private Long id;

    /**
     * app id
     */
    @Column("appId")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long appId;

    /**
     * 用户 id
     */
    @Column("userId")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    /**
     * app角色：viewer/editor/admin
     */
    @Column("appRole")
    private String appRole;

    /**
     * 创建时间
     */
    @Column("createTime")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @Column("updateTime")
    private LocalDateTime updateTime;

    @Serial
    private static final long serialVersionUID = 1L;
}