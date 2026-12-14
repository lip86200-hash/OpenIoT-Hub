# OpenIoT Hub 数据库设计文档 (V1.0)

## 1. 设计原则
- **主键规范**：所有表主键统一使用 `BIGINT UNSIGNED AUTO_INCREMENT`。
- **无外键约束**：逻辑关联通过业务层维护，避免外键锁表和迁移阻力，常用关联字段与查询字段建立显式索引。
- **时区策略**：统一使用 `DATETIME(3)` 存储 UTC/本地一致时间戳（后端 JVM 与 MySQL 会话统一设置为 `Asia/Shanghai` / `+08:00`）。
- **安全规范**：用户密码使用 BCrypt 哈希，设备密钥使用 BCrypt 或加盐 SHA-256 哈希存储（`device_secret_hash`），绝不落盘明文密钥。
- **时序扩展预留**：`iot_telemetry` 表按 `(device_id, ts)` 建联合索引，便于后续按时间分区归档或平滑迁移至 TDengine。

## 2. 数据表清单

| 表名 | 说明 |
|---|---|
| `sys_user` | 平台管理用户表 |
| `sys_role` | 角色定义表 |
| `sys_user_role` | 用户-角色关联表 |
| `iot_product` | 物联网产品定义表 |
| `iot_device` | 设备台账与认证表（含 4 字节 `device_num`） |
| `iot_device_session` | 设备连接会话记录表 |
| `iot_device_property` | 产品/设备属性物模型定义表 |
| `iot_telemetry` | 传感器遥测历史数据表 |
| `iot_alert_rule` | 设备告警规则表 |
| `iot_alert_record` | 告警触发与确认记录表 |
| `iot_command` | 下行指令模板表 |
| `iot_command_record` | 下行指令执行记录表 |

## 3. 核心表说明

### 3.1 `iot_device`
- `device_num` (`INT UNSIGNED NOT NULL UNIQUE`)：专用于自定义 TCP 二进制协议 V1 帧头中的 4 字节 `Device ID`。
- `device_key` (`VARCHAR(64) NOT NULL UNIQUE`)：MQTT / HTTP 侧使用的设备唯一标识。
- `device_secret_hash` (`VARCHAR(128) NOT NULL`)：设备密钥哈希，用于 MQTT HTTP Auth 与 TCP `0x01` 帧认证。
- `status` (`TINYINT NOT NULL DEFAULT 1`)：`1=启用, 0=禁用`。禁用后拒绝接入且拒绝上报。
- `online_status` (`TINYINT NOT NULL DEFAULT 0`)：`1=在线, 0=离线`。

### 3.2 `iot_telemetry`
- 存储设备上报的温湿度等传感器属性。
- `sequence` (`INT UNSIGNED`)：来自设备上报的消息序列号，配合 `(device_id, sequence, ts)` 用于幂等去重与排查丢包。
- `properties_json` (`JSON NOT NULL`)：完整上报属性 JSON，同时冗余常用数值列 `temperature` / `humidity`（`DECIMAL(8,2)`）以支持高效范围查询与阈值告警。
