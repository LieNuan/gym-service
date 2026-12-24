-- =============================================================
-- 24hFitness 数据库建表脚本
-- 库名：gym-user（含连字符，所有 SQL 中必须用反引号包裹）
-- 字符集：utf8mb4 / utf8mb4_0900_ai_ci（MySQL 8.0）
-- 表清单：t_member、t_coach、t_course、t_course_schedule、t_booking、t_checkin、t_admin_user、t_ai_session、t_ai_message
-- =============================================================

CREATE DATABASE IF NOT EXISTS `gym-user`
    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE `gym-user`;

SET NAMES utf8mb4;

-- -------------------------------------------------------------
-- 1. 会员/用户表
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `t_member` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `openid` varchar(64) NOT NULL COMMENT '微信 openid',
  `unionid` varchar(64) DEFAULT NULL COMMENT '微信 unionid（多端打通用）',
  `member_no` varchar(32) DEFAULT NULL COMMENT '会员卡号',
  `mobile` varchar(20) DEFAULT NULL COMMENT '手机号',
  `nickname` varchar(64) NOT NULL DEFAULT '' COMMENT '昵称',
  `avatar_url` varchar(512) NOT NULL DEFAULT '' COMMENT '头像地址',
  `gender` tinyint NOT NULL DEFAULT '0' COMMENT '性别：0未知 1男 2女',
  `birthday` date DEFAULT NULL COMMENT '生日',
  `height` decimal(5,1) DEFAULT NULL COMMENT '身高(cm)',
  `target_weight` decimal(5,1) DEFAULT NULL COMMENT '目标体重(kg)',
  `member_type` tinyint NOT NULL DEFAULT '0' COMMENT '会员类型：0非会员 1月卡 2季卡 3年卡',
  `card_start_date` date DEFAULT NULL COMMENT '会员卡生效日',
  `card_expire_date` date DEFAULT NULL COMMENT '会员卡到期日',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态：0正常 1冻结 2过期 3注销',
  `last_login_time` datetime DEFAULT NULL COMMENT '最后登录时间',
  `remark` varchar(255) NOT NULL DEFAULT '' COMMENT '备注',
  `deleted` tinyint NOT NULL DEFAULT '0' COMMENT '逻辑删除：0未删 1已删',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_openid` (`openid`),
  UNIQUE KEY `uk_member_no` (`member_no`),
  UNIQUE KEY `uk_mobile` (`mobile`),
  KEY `idx_mobile` (`mobile`),
  KEY `idx_status_expire` (`status`,`card_expire_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员/用户表';

-- -------------------------------------------------------------
-- 2. 教练表
-- 注意：本表没有 deleted 列，实体 Coach 不能声明 deleted 字段
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `t_coach` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `name` varchar(32) NOT NULL COMMENT '教练姓名',
  `avatar_url` varchar(512) NOT NULL DEFAULT '' COMMENT '头像地址',
  `gender` tinyint NOT NULL DEFAULT '0' COMMENT '性别：0未知 1男 2女',
  `mobile` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `title` varchar(64) NOT NULL DEFAULT '' COMMENT '头衔，如高级私教、团课教练',
  `specialty` varchar(255) NOT NULL DEFAULT '' COMMENT '擅长方向，如增肌减脂、体态矫正',
  `intro` varchar(500) NOT NULL DEFAULT '' COMMENT '个人简介',
  `teach_years` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '从业年限',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态：0在职 1离职',
  `sort` int NOT NULL DEFAULT '0' COMMENT '展示排序，值小的靠前',
  `remark` varchar(255) NOT NULL DEFAULT '' COMMENT '后台备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mobile` (`mobile`),
  KEY `idx_status_sort` (`status`,`sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='教练表';

-- -------------------------------------------------------------
-- 3. 课程模板表
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `t_course` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `name` varchar(64) NOT NULL COMMENT '课程名称',
  `type` tinyint NOT NULL DEFAULT '1' COMMENT '课程类型：1团课 2私教',
  `coach_id` bigint unsigned DEFAULT NULL COMMENT '默认教练ID，私教必填',
  `cover_url` varchar(512) NOT NULL DEFAULT '' COMMENT '封面图',
  `duration` smallint unsigned NOT NULL DEFAULT '60' COMMENT '单次时长（分钟）',
  `capacity` smallint unsigned NOT NULL DEFAULT '10' COMMENT '默认容量',
  `price` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '单次价格',
  `level` tinyint NOT NULL DEFAULT '0' COMMENT '难度：0不限 1初级 2中级 3高级',
  `description` varchar(500) NOT NULL DEFAULT '' COMMENT '课程介绍',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态：0上架 1下架',
  `sort` int NOT NULL DEFAULT '0' COMMENT '展示排序，值小的靠前',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_type_status` (`type`,`status`),
  KEY `idx_coach` (`coach_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课程模板表';

-- -------------------------------------------------------------
-- 4. 课程排期表
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `t_course_schedule` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `course_id` bigint unsigned NOT NULL COMMENT '课程ID',
  `course_type` tinyint NOT NULL DEFAULT '1' COMMENT '课程类型冗余：1团课 2私教',
  `coach_id` bigint unsigned NOT NULL COMMENT '教练ID',
  `course_name` varchar(64) NOT NULL DEFAULT '' COMMENT '课程名称冗余',
  `coach_name` varchar(32) NOT NULL DEFAULT '' COMMENT '教练姓名冗余',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime NOT NULL COMMENT '结束时间',
  `capacity` smallint unsigned NOT NULL DEFAULT '10' COMMENT '名额',
  `booked_count` smallint unsigned NOT NULL DEFAULT '0' COMMENT '已预约人数',
  `room` varchar(64) NOT NULL DEFAULT '' COMMENT '上课地点',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态：0正常 1已取消',
  `remark` varchar(255) NOT NULL DEFAULT '' COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_start_status` (`start_time`,`status`),
  KEY `idx_course` (`course_id`),
  KEY `idx_coach_start` (`coach_id`,`start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课程排期表';

-- -------------------------------------------------------------
-- 5. 课程预约表
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `t_booking` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `member_id` bigint unsigned NOT NULL COMMENT '会员ID',
  `schedule_id` bigint unsigned NOT NULL COMMENT '排期ID',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态：0已预约 1已取消 2已签到 3爽约',
  `cancel_time` datetime DEFAULT NULL COMMENT '取消时间',
  `cancel_reason` varchar(255) NOT NULL DEFAULT '' COMMENT '取消原因',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '预约时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  -- 同一会员同一排期只允许一条记录：重复预约的并发兜底，取消后复用原记录
  UNIQUE KEY `uk_member_schedule` (`member_id`,`schedule_id`),
  KEY `idx_member_status` (`member_id`,`status`),
  KEY `idx_schedule_status` (`schedule_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课程预约表';

-- -------------------------------------------------------------
-- 6. 签到记录表
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `t_checkin` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `member_id` bigint unsigned NOT NULL COMMENT '会员ID',
  `booking_id` bigint unsigned DEFAULT NULL COMMENT '预约ID，纯入场时为空',
  `schedule_id` bigint unsigned DEFAULT NULL COMMENT '排期ID，纯入场时为空',
  `checkin_type` tinyint NOT NULL DEFAULT '1' COMMENT '签到类型：1课程签到 2入场',
  `checkin_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '签到时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_member_time` (`member_id`,`checkin_time`),
  KEY `idx_schedule` (`schedule_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='签到记录表';

-- -------------------------------------------------------------
-- 7. 后台管理员表
-- 注意：本表没有 deleted 列，实体 AdminUser 不能声明 deleted 字段
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `t_admin_user` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `username` varchar(32) NOT NULL COMMENT '登录账号',
  `password` varchar(100) NOT NULL COMMENT 'BCrypt加密后的密码',
  `nickname` varchar(64) NOT NULL DEFAULT '' COMMENT '显示姓名',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态：0启用 1禁用',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='后台管理员表';

-- -------------------------------------------------------------
-- 8. AI 会话表
-- 归属校验统一使用 member_id + session_id 双条件
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `t_ai_session` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `member_id` bigint unsigned NOT NULL COMMENT '会员ID',
  `session_id` varchar(64) NOT NULL COMMENT '会话ID',
  `title` varchar(64) NOT NULL DEFAULT '' COMMENT '会话标题',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_session` (`member_id`,`session_id`),
  KEY `idx_member_updated` (`member_id`,`updated_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 会话表';

-- -------------------------------------------------------------
-- 9. AI 消息流水表
-- 每轮对话成功后即时追加一条，禁止整段 JSON 存储
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `t_ai_message` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `session_id` varchar(64) NOT NULL COMMENT '会话ID',
  `role` varchar(16) NOT NULL COMMENT '角色：user 用户 assistant 助手',
  `content` text NOT NULL COMMENT '消息内容',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_session_id` (`session_id`,`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 消息流水表';
