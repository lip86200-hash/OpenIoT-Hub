# OpenIoT Hub 系统架构设计

## 1. 架构总览

OpenIoT Hub 采用**模块化单体架构**，兼顾个人/团队轻量自部署与清晰的协议扩展边界：

```mermaid
flowchart LR
    subgraph Devices["端侧设备 / 模拟器"]
        D1["STM32 + SHT30 / Python TCP 模拟器"]
        D2["MQTT 设备 / Python MQTT 模拟器"]
    end

    subgraph Access["协议接入层 (open-iot-protocol)"]
        TCP["Netty TCP Server :9001\n(AA 55 二进制状态机解码)"]
        EMQX["EMQX 5.x Broker :1883\n(HTTP Auth/ACL + Webhook)"]
        PAHO["Eclipse Paho 订阅客户端"]
    end

    subgraph Core["核心业务层 (open-iot-core)"]
        DEV["设备管理 & BCrypt 鉴权"]
        TEL["遥测解析 / 校验 / 去重"]
        ALT["阈值与离线告警引擎"]
    end

    subgraph Storage["存储与推送"]
        MYSQL[("MySQL 8\n台账/遥测/告警")]
        REDIS[("Redis 7\n会话/缓存")]
        WS["WebSocket :8080/ws/realtime"]
    end

    subgraph Web["管理后台 (frontend)"]
        VUE["Vue 3 + TypeScript + Element Plus + ECharts"]
    end

    D1 -->|"TCP 二进制帧 V1"| TCP
    D2 -->|"MQTT 3.1.1"| EMQX
    EMQX -->|"HTTP Auth/ACL/Webhook"| Core
    EMQX -->|"Topic 订阅"| PAHO
    TCP --> Core
    PAHO --> Core
    Core --> MYSQL
    Core --> REDIS
    Core -->|"ApplicationEvent"| WS
    WS -->|"实时曲线 / 状态 / 告警"| VUE
    VUE -->|"REST API (JWT)"| Core
```

## 2. 模块职责划分

| 模块 | 职责 | 关键类 |
|---|---|---|
| `open-iot-common` | 统一响应体、错误码、全局异常处理、BCrypt 配置 | `Result`, `BizException`, `GlobalExceptionHandler` |
| `open-iot-core` | 产品/设备生命周期、密钥哈希鉴权、遥测校验与幂等去重、告警规则引擎 | `DeviceService`, `TelemetryService`, `AlertService`, `DashboardService` |
| `open-iot-protocol` | EMQX 业务 Topic 订阅、Netty 自定义二进制 TCP 协议 V1 编解码与长连接管理 | `MqttSubscriberService`, `TcpFrameDecoder`, `TcpChannelHandler`, `NettyTcpServer` |
| `open-iot-app` | Spring Boot 启动入口、JWT 安全链、REST API、EMQX 回调、WebSocket 推送 | `SecurityConfig`, `EmqxCallbackController`, `RealtimeWebSocketHandler` |

## 3. 核心数据流（端到端闭环）

1. **设备注册**：管理员在 Web 后台或 API 注册设备，平台生成 4 字节短编号 `device_num`、`deviceKey` 与随机 `deviceSecret`（仅返回一次明文，数据库存 BCrypt 哈希）。
2. **连接鉴权**：
   * MQTT 设备通过 EMQX 发起 `CONNECT`，EMQX 回调 `/api/v1/emqx/auth` 与 `/api/v1/emqx/acl` 动态放行；
   * TCP 设备连接 `:9001` 后发送 `0x01` 认证帧，Netty 校验 `deviceKey + deviceSecret` 与 `device_num` 一致性并返回 `0x81` ACK。
3. **数据入库与事件驱动**：`TelemetryService.ingest` 校验设备启用状态、时间戳、数值类型并按 `(deviceId, sequence, ts)` 去重落盘 `iot_telemetry`，随后发布 `TelemetryIngestedEvent`。
4. **告警与实时推送**：`AlertService` 监听事件匹配阈值规则并落库 `iot_alert_record`；`RealtimeWebSocketHandler` 将遥测与告警即时广播至前端 ECharts 曲线。
