-- OpenIoT Hub MySQL 8 Initialization Script (V1.0)
CREATE DATABASE IF NOT EXISTS `open_iot_hub`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE `open_iot_hub`;

-- 1. sys_user
CREATE TABLE IF NOT EXISTS `sys_user` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(64) NOT NULL COMMENT '登录用户名',
  `password_hash` VARCHAR(128) NOT NULL COMMENT 'BCrypt 密码哈希',
  `nickname` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '显示名称',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1=启用, 0=禁用',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_user_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='平台用户表';

-- 2. sys_role
CREATE TABLE IF NOT EXISTS `sys_role` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `role_code` VARCHAR(32) NOT NULL COMMENT '角色编码',
  `role_name` VARCHAR(64) NOT NULL COMMENT '角色名称',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';

-- 3. sys_user_role
CREATE TABLE IF NOT EXISTS `sys_user_role` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `role_id` BIGINT UNSIGNED NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`, `role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户角色关联表';

-- 4. iot_product
CREATE TABLE IF NOT EXISTS `iot_product` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `product_key` VARCHAR(64) NOT NULL COMMENT '产品唯一标识',
  `product_name` VARCHAR(128) NOT NULL COMMENT '产品名称',
  `protocol_type` VARCHAR(16) NOT NULL DEFAULT 'MQTT' COMMENT '默认接入协议: MQTT/TCP',
  `description` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '产品描述',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_key` (`product_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='物联网产品表';

-- 5. iot_device
CREATE TABLE IF NOT EXISTS `iot_device` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `device_num` INT UNSIGNED NOT NULL COMMENT '4字节无符号短ID, 用于TCP二进制帧头',
  `device_name` VARCHAR(128) NOT NULL COMMENT '设备名称',
  `device_key` VARCHAR(64) NOT NULL COMMENT '设备唯一Key',
  `device_secret_hash` VARCHAR(128) NOT NULL COMMENT '设备密钥哈希(BCrypt)',
  `product_id` BIGINT UNSIGNED NOT NULL COMMENT '所属产品ID',
  `protocol_type` VARCHAR(16) NOT NULL DEFAULT 'MQTT' COMMENT '接入协议: MQTT/TCP',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1=启用, 0=禁用',
  `online_status` TINYINT NOT NULL DEFAULT 0 COMMENT '1=在线, 0=离线',
  `last_seen` DATETIME(3) NULL DEFAULT NULL COMMENT '最后活跃时间',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_device_num` (`device_num`),
  UNIQUE KEY `uk_device_key` (`device_key`),
  KEY `idx_device_product` (`product_id`),
  KEY `idx_device_online` (`online_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='物联网设备表';

-- 6. iot_device_session
CREATE TABLE IF NOT EXISTS `iot_device_session` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `device_id` BIGINT UNSIGNED NOT NULL,
  `protocol_type` VARCHAR(16) NOT NULL COMMENT 'MQTT/TCP',
  `client_ip` VARCHAR(64) NOT NULL DEFAULT '',
  `connected_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `disconnected_at` DATETIME(3) NULL DEFAULT NULL,
  `active` TINYINT NOT NULL DEFAULT 1 COMMENT '1=活跃, 0=已断开',
  PRIMARY KEY (`id`),
  KEY `idx_session_device` (`device_id`, `active`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='设备会话表';

-- 7. iot_device_property
CREATE TABLE IF NOT EXISTS `iot_device_property` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `product_id` BIGINT UNSIGNED NOT NULL,
  `identifier` VARCHAR(64) NOT NULL COMMENT '属性标识符, 如 temperature',
  `name` VARCHAR(64) NOT NULL COMMENT '属性名称',
  `data_type` VARCHAR(16) NOT NULL DEFAULT 'FLOAT' COMMENT 'FLOAT/INT/BOOL/STRING',
  `unit` VARCHAR(16) NOT NULL DEFAULT '' COMMENT '单位, 如 °C, %',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_prop` (`product_id`, `identifier`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='设备属性定义表';

-- 8. iot_telemetry
CREATE TABLE IF NOT EXISTS `iot_telemetry` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `device_id` BIGINT UNSIGNED NOT NULL,
  `sequence` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '设备上报序列号',
  `ts` DATETIME(3) NOT NULL COMMENT '数据上报时间戳',
  `temperature` DECIMAL(8,2) NULL DEFAULT NULL COMMENT '温度',
  `humidity` DECIMAL(8,2) NULL DEFAULT NULL COMMENT '湿度',
  `properties_json` JSON NOT NULL COMMENT '完整属性JSON',
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_telemetry_device_ts` (`device_id`, `ts`),
  KEY `idx_telemetry_ts` (`ts`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='传感器遥测数据表';

-- 9. iot_alert_rule
CREATE TABLE IF NOT EXISTS `iot_alert_rule` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `rule_name` VARCHAR(128) NOT NULL,
  `product_id` BIGINT UNSIGNED NULL DEFAULT NULL COMMENT '为空表示全局或按device_id匹配',
  `device_id` BIGINT UNSIGNED NULL DEFAULT NULL,
  `metric` VARCHAR(32) NOT NULL COMMENT 'temperature / humidity / offline',
  `operator` VARCHAR(8) NOT NULL COMMENT 'GT / LT / EQ',
  `threshold` DECIMAL(10,2) NULL DEFAULT NULL,
  `severity` VARCHAR(16) NOT NULL DEFAULT 'WARNING' COMMENT 'INFO/WARNING/CRITICAL',
  `enabled` TINYINT NOT NULL DEFAULT 1,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_rule_device` (`device_id`, `enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='告警规则表';

-- 10. iot_alert_record
CREATE TABLE IF NOT EXISTS `iot_alert_record` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `rule_id` BIGINT UNSIGNED NOT NULL,
  `device_id` BIGINT UNSIGNED NOT NULL,
  `metric` VARCHAR(32) NOT NULL,
  `trigger_value` VARCHAR(64) NOT NULL DEFAULT '',
  `message` VARCHAR(255) NOT NULL,
  `severity` VARCHAR(16) NOT NULL DEFAULT 'WARNING',
  `status` VARCHAR(16) NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN/ACKED/RESOLVED',
  `triggered_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `acked_at` DATETIME(3) NULL DEFAULT NULL,
  `resolved_at` DATETIME(3) NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_alert_device_status` (`device_id`, `status`),
  KEY `idx_alert_triggered` (`triggered_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='告警记录表';

-- 11. iot_command
CREATE TABLE IF NOT EXISTS `iot_command` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `product_id` BIGINT UNSIGNED NOT NULL,
  `cmd_code` VARCHAR(64) NOT NULL,
  `cmd_name` VARCHAR(128) NOT NULL,
  `payload_schema` JSON NULL DEFAULT NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_cmd` (`product_id`, `cmd_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='下行指令定义表';

-- 12. iot_command_record
CREATE TABLE IF NOT EXISTS `iot_command_record` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `device_id` BIGINT UNSIGNED NOT NULL,
  `cmd_code` VARCHAR(64) NOT NULL,
  `payload_json` JSON NOT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'SENT' COMMENT 'SENT/ACKED/TIMEOUT/FAILED',
  `sent_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `acked_at` DATETIME(3) NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_cmd_record_device` (`device_id`, `sent_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='下行指令记录表';

-- Seed default roles
INSERT IGNORE INTO `sys_role` (`role_code`, `role_name`) VALUES
  ('ROLE_ADMIN', '系统管理员'),
  ('ROLE_USER', '普通用户');
