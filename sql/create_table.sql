create database if not exists ai_no_code_db;

use ai_no_code_db;

-- 用户表
create table if not exists user
(
    id           bigint auto_increment comment 'id' primary key,
    userAccount  varchar(256)                           not null comment '账号',
    userPassword varchar(512)                           not null comment '密码',
    userName     varchar(256)                           null comment '用户昵称',
    userAvatar   varchar(1024)                          null comment '用户头像',
    userProfile  varchar(512)                           null comment '用户简介',
    userRole     varchar(256) default 'user'            not null comment '用户角色：user/admin/member',
    editTime     datetime     default CURRENT_TIMESTAMP not null comment '编辑时间',
    createTime   datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime   datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete     tinyint      default 0                 not null comment '是否删除',
    UNIQUE KEY uk_userAccount (userAccount),
    INDEX idx_userName (userName)
) comment '用户' collate = utf8mb4_unicode_ci;

-- 应用表
create table app
(
    id           bigint auto_increment comment 'id' primary key,
    appName      varchar(256)                       null comment '应用名称',
    cover        varchar(512)                       null comment '应用封面',
    initPrompt   text                               null comment '应用初始化的 prompt',
    codeGenType  varchar(64)                        null comment '代码生成类型（枚举）',
    deployKey    varchar(64)                        null comment '部署标识',
    deployedTime datetime                           null comment '部署时间',
    priority     int      default 0                 not null comment '优先级',
    turnCount    int      default 0                 not null comment '对话轮数',
    userId       bigint                             not null comment '创建用户id',
    isPublic     tinyint(1)                         not null default 0 comment '是否公开(0否，1是)',
    isTeam       tinyint(1)                         not null default 0 comment '是否为团队应用(0否，1是)',
    thumbCount   int      default 0 comment '点赞数',
    editTime     datetime default CURRENT_TIMESTAMP not null comment '编辑时间',
    createTime   datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime   datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete     tinyint  default 0                 not null comment '是否删除',
    UNIQUE KEY uk_deployKey (deployKey), -- 确保部署标识唯一
    INDEX idx_appName (appName),         -- 提升基于应用名称的查询性能
    INDEX idx_userId (userId)            -- 提升基于用户 ID 的查询性能
) comment '应用' collate = utf8mb4_unicode_ci;

-- 空间用户关联表
CREATE TABLE `app_user`
(
    `id`         bigint(20)  NOT NULL AUTO_INCREMENT COMMENT 'id',
    `appId`      bigint(20)  NOT NULL COMMENT 'app id',
    `userId`     bigint(20)  NOT NULL COMMENT '用户 id',
    `appRole`    varchar(64) NOT NULL COMMENT 'app角色：viewer/editor/admin',
    `createTime` datetime(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0) COMMENT '创建时间',
    `updateTime` datetime(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0) ON UPDATE CURRENT_TIMESTAMP(0) COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE,
    UNIQUE INDEX `uk_appId_userId` (`appId`, `userId`) USING BTREE,
    INDEX `idx_appId` (`appId`) USING BTREE,
    INDEX `idx_userId` (`userId`) USING BTREE
) COLLATE = utf8mb4_unicode_ci COMMENT = '空间用户关联';

-- 对话历史表
create table chat_history
(
    id          bigint auto_increment comment 'id' primary key,
    message     text                               not null comment '消息',
    messageType varchar(32)                        not null comment 'user/ai',
    appId       bigint                             not null comment '应用id',
    status      int(1)                             not null default 0 comment '消息状态 0正常 1手动中断 2AI异常中断',
    userId      bigint                             not null comment '创建用户id',
    type        varchar(255)                       null comment '消息类型(text,image)',
    onlyId      varchar(255)                       null comment '相同消息字符',
    parentId    bigint                             null comment '父消息id（用于上下文关联）',
    createTime  datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime  datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete    tinyint  default 0                 not null comment '是否删除',
    INDEX idx_appId (appId),                       -- 提升基于应用的查询性能
#     INDEX idx_parentId (parentId),
    INDEX idx_createTime (createTime),             -- 提升基于时间的查询性能
    INDEX idx_appId_createTime (appId, createTime) -- 游标查询核心索引
) comment '对话历史' collate = utf8mb4_unicode_ci;

-- 应用点赞关联表
CREATE TABLE `thumb`
(
    `id`         bigint(20)  NOT NULL AUTO_INCREMENT,
    `userId`     bigint(20)  NOT NULL,
    `appId`      bigint(20)  NOT NULL,
    `createTime` datetime(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0) COMMENT '创建时间',
    PRIMARY KEY (`id`) USING BTREE,
    UNIQUE INDEX `idx_userId_appId` (`userId`, `appId`) USING BTREE
) comment '应用点赞' COLLATE = utf8mb4_unicode_ci;
