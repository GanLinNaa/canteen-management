-- ============================================================
-- 食堂管理系统数据库初始化脚本
-- MySQL 8.0 / utf8mb4
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 创建数据库（若不存在）
CREATE DATABASE IF NOT EXISTS `canteen` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `canteen`;

-- ------------------------------------------------------------
-- 1. 管理员表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`    VARCHAR(64)  NOT NULL COMMENT '用户名',
    `password`    VARCHAR(128) NOT NULL COMMENT '密码（BCrypt 加密）',
    `nickname`    VARCHAR(64)  DEFAULT NULL COMMENT '昵称',
    `role`        VARCHAR(32)  DEFAULT 'ADMIN' COMMENT '角色（预留 RBAC 扩展）',
    `status`      TINYINT      DEFAULT 1 COMMENT '状态：1 启用 0 禁用',
    `create_time` DATETIME     DEFAULT NULL COMMENT '创建时间',
    `update_time` DATETIME     DEFAULT NULL COMMENT '更新时间',
    `deleted`     TINYINT      DEFAULT 0 COMMENT '逻辑删除：0 未删 1 已删',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '管理员表';

-- ------------------------------------------------------------
-- 2. 菜品表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `dish`;
CREATE TABLE `dish` (
    `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`        VARCHAR(128)  NOT NULL COMMENT '菜品名称',
    `category`    VARCHAR(32)   NOT NULL COMMENT '类别（荤/半荤/素/汤，字典）',
    `price`       DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '价格（由配方自动计算）',
    `remark`      VARCHAR(512)  DEFAULT NULL COMMENT '备注',
    `status`      TINYINT       DEFAULT 1 COMMENT '状态：1 启用 0 停用',
    `create_time` DATETIME      DEFAULT NULL COMMENT '创建时间',
    `update_time` DATETIME      DEFAULT NULL COMMENT '更新时间',
    `deleted`     TINYINT       DEFAULT 0 COMMENT '逻辑删除：0 未删 1 已删',
    PRIMARY KEY (`id`),
    KEY `idx_name` (`name`),
    KEY `idx_category` (`category`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '菜品表';

-- ------------------------------------------------------------
-- 3. 配方明细表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `dish_material`;
CREATE TABLE `dish_material` (
    `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    `dish_id`     BIGINT        NOT NULL COMMENT '菜品 ID',
    `material_name` VARCHAR(128) NOT NULL COMMENT '材料名称',
    `quantity`    DECIMAL(12, 3) NOT NULL DEFAULT 0 COMMENT '用量',
    `unit`        VARCHAR(32)   NOT NULL DEFAULT 'g' COMMENT '单位（kg/g/个/份/毫升等，字典）',
    `unit_price`  DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '单位价格（元）',
    `amount`      DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '小计金额 = quantity * unit_price',
    `create_time` DATETIME      DEFAULT NULL COMMENT '创建时间',
    `update_time` DATETIME      DEFAULT NULL COMMENT '更新时间',
    `deleted`     TINYINT       DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_dish_id` (`dish_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '配方明细表';

-- ------------------------------------------------------------
-- 4. 生成规则表（餐次 + 类别 + 数量）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `menu_rule`;
CREATE TABLE `menu_rule` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `meal_type`   VARCHAR(32) NOT NULL COMMENT '餐次（早/中/晚）',
    `category`    VARCHAR(32) NOT NULL COMMENT '类别（荤/半荤/素/汤）',
    `quantity`    INT         NOT NULL DEFAULT 0 COMMENT '抽取数量',
    `create_time` DATETIME    DEFAULT NULL COMMENT '创建时间',
    `update_time` DATETIME    DEFAULT NULL COMMENT '更新时间',
    `deleted`     TINYINT     DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_meal_category` (`meal_type`, `category`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '周食谱生成规则表';

-- ------------------------------------------------------------
-- 5. 周食谱明细表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `week_menu`;
CREATE TABLE `week_menu` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `week_start_date` DATE         NOT NULL COMMENT '本周起始日（周一）',
    `day_of_week`     INT          NOT NULL COMMENT '星期：1 周一 ~ 7 周日',
    `meal_type`       VARCHAR(32)  NOT NULL COMMENT '餐次（早/中/晚）',
    `category`        VARCHAR(32)  NOT NULL COMMENT '类别（荤/半荤/素/汤）',
    `dish_id`         BIGINT       DEFAULT NULL COMMENT '菜品 ID',
    `dish_name`       VARCHAR(128) DEFAULT NULL COMMENT '菜品名称（冗余，便于展示）',
    `status`          VARCHAR(32)  NOT NULL DEFAULT 'draft' COMMENT '状态：draft 草稿 / published 已发布',
    `create_time`     DATETIME     DEFAULT NULL COMMENT '创建时间',
    `update_time`     DATETIME     DEFAULT NULL COMMENT '更新时间',
    `deleted`         TINYINT      DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_week` (`week_start_date`),
    KEY `idx_dish` (`dish_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '周食谱明细表';

-- ------------------------------------------------------------
-- 6. 季度表（起止周范围）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `quarter`;
CREATE TABLE `quarter` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`            VARCHAR(64)  NOT NULL COMMENT '季度名称',
    `start_week_date` DATE         NOT NULL COMMENT '起始周（周一）',
    `end_week_date`   DATE         NOT NULL COMMENT '结束周（周一）',
    `remark`          VARCHAR(255) DEFAULT NULL COMMENT '备注',
    `create_time`     DATETIME     DEFAULT NULL COMMENT '创建时间',
    `update_time`     DATETIME     DEFAULT NULL COMMENT '更新时间',
    `deleted`         TINYINT      DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_week_range` (`start_week_date`, `end_week_date`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '季度表';

-- ------------------------------------------------------------
-- 7. 系统配置表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `sys_config`;
CREATE TABLE `sys_config` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `config_key`  VARCHAR(64)  NOT NULL COMMENT '配置键',
    `config_value` VARCHAR(256) DEFAULT NULL COMMENT '配置值',
    `remark`      VARCHAR(256) DEFAULT NULL COMMENT '说明',
    `create_time` DATETIME     DEFAULT NULL COMMENT '创建时间',
    `update_time` DATETIME     DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统配置表';

-- ============================================================
-- 初始化数据
-- ============================================================

-- 管理员账号 admin / 123456（BCrypt 加密）
INSERT INTO `sys_user` (`username`, `password`, `nickname`, `role`, `status`, `create_time`, `update_time`)
VALUES ('admin', '$2a$10$RE1GmMO41iZDS.NI6YSBaOabfpKkdXSJEFjJJ40SVnwRnfwcYXi7O', '系统管理员', 'ADMIN', 1, NOW(), NOW());

-- 默认生成规则（午餐：荤2 半荤1 素2 汤1；早餐：半荤1 素2 汤1；晚餐：荤2 半荤1 素2 汤1）
INSERT INTO `menu_rule` (`meal_type`, `category`, `quantity`, `create_time`, `update_time`) VALUES
('早', '荤', 0, NOW(), NOW()),
('早', '半荤', 1, NOW(), NOW()),
('早', '素', 2, NOW(), NOW()),
('早', '汤', 1, NOW(), NOW()),
('中', '荤', 2, NOW(), NOW()),
('中', '半荤', 1, NOW(), NOW()),
('中', '素', 2, NOW(), NOW()),
('中', '汤', 1, NOW(), NOW()),
('晚', '荤', 2, NOW(), NOW()),
('晚', '半荤', 1, NOW(), NOW()),
('晚', '素', 2, NOW(), NOW()),
('晚', '汤', 1, NOW(), NOW());

-- 系统配置
INSERT INTO `sys_config` (`config_key`, `config_value`, `remark`, `create_time`, `update_time`) VALUES
('auto_generate_cron', '0 0 23 ? * SUN', '每周自动生成时间（cron 表达式），默认每周日 23:00', NOW(), NOW()),
('max_repeat_per_week', '1', '同一菜品每周最大重复次数', NOW(), NOW());

SET FOREIGN_KEY_CHECKS = 1;
