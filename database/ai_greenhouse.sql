/*
 Navicat Premium Dump SQL

 Source Server         : localhost_3306
 Source Server Type    : MySQL
 Source Server Version : 80043 (8.0.43)
 Source Host           : localhost:3306
 Source Schema         : greenhouse_management

 Target Server Type    : MySQL
 Target Server Version : 80043 (8.0.43)
 File Encoding         : 65001

 Date: 06/01/2026 00:37:26
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for crop_batch
-- ----------------------------
DROP TABLE IF EXISTS `crop_batch`;
CREATE TABLE `crop_batch`  (
  `batch_id` int NOT NULL AUTO_INCREMENT COMMENT '批次编号',
  `crop_id` int NOT NULL COMMENT '果蔬编号',
  `crop_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '果蔬名称',
  `greenhouse_id` int NOT NULL COMMENT '大棚编号',
  `planting_date` datetime NOT NULL COMMENT '种植日期',
  `harvest_date` datetime NULL DEFAULT NULL COMMENT '结束日期',
  PRIMARY KEY (`batch_id`) USING BTREE,
  INDEX `idx_crop_id`(`crop_id` ASC) USING BTREE,
  INDEX `idx_greenhouse_id`(`greenhouse_id` ASC) USING BTREE,
  INDEX `idx_planting_date`(`planting_date` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '果蔬批次记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for crop_growth_stages
-- ----------------------------
DROP TABLE IF EXISTS `crop_growth_stages`;
CREATE TABLE `crop_growth_stages`  (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `crop_id` int NOT NULL COMMENT '果蔬编号',
  `stage_order` int NOT NULL COMMENT '阶段顺序(1,2,3...)',
  `stage_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '阶段名称',
  `duration_days` int NOT NULL COMMENT '阶段时长(天)',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_crop_id`(`crop_id` ASC) USING BTREE,
  INDEX `idx_stage_order`(`stage_order` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '果蔬生长阶段表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for crop_species
-- ----------------------------
DROP TABLE IF EXISTS `crop_species`;
CREATE TABLE `crop_species`  (
  `crop_id` int NOT NULL AUTO_INCREMENT COMMENT '果蔬编号',
  `crop_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '果蔬名称',
  `total_growth_days` int NOT NULL COMMENT '种植总时长(天)',
  PRIMARY KEY (`crop_id`) USING BTREE,
  UNIQUE INDEX `crop_name`(`crop_name` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '果蔬种类表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for crop_threshold
-- ----------------------------
DROP TABLE IF EXISTS `crop_threshold`;
CREATE TABLE `crop_threshold`  (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `crop_id` int NOT NULL COMMENT '果蔬编号',
  `parameter_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '数值名称(温度/湿度/光照等)',
  `threshold_level` int NOT NULL COMMENT '阈值等级(1-4)',
  `threshold_value` float NOT NULL COMMENT '阈值数值',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_crop_parameter`(`crop_id` ASC, `parameter_name` ASC, `threshold_level` ASC) USING BTREE,
  INDEX `idx_crop_id`(`crop_id` ASC) USING BTREE,
  INDEX `idx_parameter`(`parameter_name` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 97 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '作物环境数值阈值表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for farming_operation
-- ----------------------------
DROP TABLE IF EXISTS `farming_operation`;
CREATE TABLE `farming_operation`  (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `greenhouse_id` int NOT NULL,
  `crop_id` int NULL DEFAULT NULL COMMENT '果蔬编号',
  `batch_id` int NULL DEFAULT NULL COMMENT '果蔬批次',
  `operation_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '农事名称',
  `operation_details` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '农事详情',
  `image_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '图片链接',
  `operation_time` datetime NOT NULL COMMENT '农事时间',
  `user_id` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户编号',
  `user_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `assigner_id` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '指派人编号',
  `deadline` datetime NULL DEFAULT NULL COMMENT '截止日期',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_crop_id`(`crop_id` ASC) USING BTREE,
  INDEX `idx_batch_id`(`batch_id` ASC) USING BTREE,
  INDEX `idx_operation_time`(`operation_time` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 19 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '农事操作记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for greenhouse
-- ----------------------------
DROP TABLE IF EXISTS `greenhouse`;
CREATE TABLE `greenhouse`  (
  `greenhouse_id` int NOT NULL AUTO_INCREMENT COMMENT '大棚编号',
  `greenhouse_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '大棚名称',
  `batch_id` int NULL DEFAULT NULL,
  `crop_id` int NULL DEFAULT NULL,
  PRIMARY KEY (`greenhouse_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '大棚编号表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for greenhouse_co2
-- ----------------------------
DROP TABLE IF EXISTS `greenhouse_co2`;
CREATE TABLE `greenhouse_co2`  (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `greenhouse_id` int NOT NULL COMMENT '大棚编号',
  `data` float NOT NULL COMMENT '二氧化碳浓度值(%)',
  `collection_time` datetime NOT NULL COMMENT '采集时间',
  `batch_id` int NULL DEFAULT NULL COMMENT '批次编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_greenhouse_id`(`greenhouse_id` ASC) USING BTREE,
  INDEX `idx_collection_time`(`collection_time` ASC) USING BTREE,
  INDEX `idx_batch_id`(`batch_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1319 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '大棚二氧化碳浓度表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for greenhouse_humidity_air
-- ----------------------------
DROP TABLE IF EXISTS `greenhouse_humidity_air`;
CREATE TABLE `greenhouse_humidity_air`  (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `greenhouse_id` int NOT NULL COMMENT '大棚编号',
  `data` float NOT NULL COMMENT '空气湿度值(%)',
  `collection_time` datetime NOT NULL COMMENT '采集时间',
  `batch_id` int NULL DEFAULT NULL COMMENT '批次编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_greenhouse_id`(`greenhouse_id` ASC) USING BTREE,
  INDEX `idx_collection_time`(`collection_time` ASC) USING BTREE,
  INDEX `idx_batch_id`(`batch_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1319 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '大棚空气湿度表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for greenhouse_humidity_soil
-- ----------------------------
DROP TABLE IF EXISTS `greenhouse_humidity_soil`;
CREATE TABLE `greenhouse_humidity_soil`  (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `greenhouse_id` int NOT NULL COMMENT '大棚编号',
  `data` float NOT NULL COMMENT '土壤湿度值(%)',
  `collection_time` datetime NOT NULL COMMENT '采集时间',
  `batch_id` int NULL DEFAULT NULL COMMENT '批次编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_greenhouse_id`(`greenhouse_id` ASC) USING BTREE,
  INDEX `idx_collection_time`(`collection_time` ASC) USING BTREE,
  INDEX `idx_batch_id`(`batch_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1319 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '大棚土壤湿度表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for greenhouse_light
-- ----------------------------
DROP TABLE IF EXISTS `greenhouse_light`;
CREATE TABLE `greenhouse_light`  (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `greenhouse_id` int NOT NULL COMMENT '大棚编号',
  `data` float NOT NULL COMMENT '光照值(lux)',
  `collection_time` datetime NOT NULL COMMENT '采集时间',
  `batch_id` int NULL DEFAULT NULL COMMENT '批次编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_greenhouse_id`(`greenhouse_id` ASC) USING BTREE,
  INDEX `idx_collection_time`(`collection_time` ASC) USING BTREE,
  INDEX `idx_batch_id`(`batch_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1319 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '大棚光照表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for greenhouse_oxygen
-- ----------------------------
DROP TABLE IF EXISTS `greenhouse_oxygen`;
CREATE TABLE `greenhouse_oxygen`  (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `greenhouse_id` int NOT NULL COMMENT '大棚编号',
  `data` float NOT NULL COMMENT '氧气浓度值(%)',
  `collection_time` datetime NOT NULL COMMENT '采集时间',
  `batch_id` int NULL DEFAULT NULL COMMENT '批次编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_greenhouse_id`(`greenhouse_id` ASC) USING BTREE,
  INDEX `idx_collection_time`(`collection_time` ASC) USING BTREE,
  INDEX `idx_batch_id`(`batch_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1319 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '大棚氧气浓度表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for greenhouse_temperature
-- ----------------------------
DROP TABLE IF EXISTS `greenhouse_temperature`;
CREATE TABLE `greenhouse_temperature`  (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `greenhouse_id` int NOT NULL COMMENT '大棚编号',
  `data` float NOT NULL COMMENT '环境温度值(℃)',
  `collection_time` datetime NOT NULL COMMENT '采集时间',
  `batch_id` int NULL DEFAULT NULL COMMENT '批次编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_greenhouse_id`(`greenhouse_id` ASC) USING BTREE,
  INDEX `idx_collection_time`(`collection_time` ASC) USING BTREE,
  INDEX `idx_batch_id`(`batch_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1319 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '大棚环境温度表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for user
-- ----------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user`  (
  `user_id` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户编号(手机号码)',
  `user_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户姓名',
  `user_password` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户密码(加密存储)',
  `user_level` int NOT NULL DEFAULT 3 COMMENT '用户等级(1:超级管理员, 2:管理员,3:普通用户)',
  PRIMARY KEY (`user_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户表' ROW_FORMAT = Dynamic;


DROP TABLE IF EXISTS `SPRING_AI_CHAT_MEMORY`;
CREATE TABLE `SPRING_AI_CHAT_MEMORY` (
    `conversation_id` VARCHAR(36) NOT NULL,
    `content` TEXT NOT NULL,
    `type` VARCHAR(10) NOT NULL CHECK (`type` IN ('SYSTEM', 'USER', 'ASSISTANT', 'TOOL')),
    `timestamp` TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (`conversation_id`, `timestamp`),
    INDEX `idx_conversation_id` (`conversation_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

DROP TABLE IF EXISTS `conversations`;
CREATE TABLE `conversations` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` VARCHAR(64) NOT NULL,
    `conversation_id` VARCHAR(36) NOT NULL UNIQUE,
    `title` VARCHAR(200) DEFAULT '新对话',
    `is_visible` TINYINT(1) NOT NULL DEFAULT 1,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_user_visible` (`user_id`, `is_visible`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET FOREIGN_KEY_CHECKS = 1;
