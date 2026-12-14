# OpenIoT Hub

[English](README.md) | **中文**

轻量级、可自部署、开发者友好的开源物联网设备接入与管理平台。

## 核心特性
- **设备与产品管理**：产品定义、设备注册、4 字节短编号 (`device_num`)、BCrypt 设备密钥哈希、启用/禁用动态生效。
- **双协议接入**：
  - **MQTT 3.1.1**：基于 EMQX 5.x + HTTP 动态认证/ACL + Webhook 上下线事件 + Eclipse Paho 订阅入库。
  - **自定义 TCP 二进制协议 V1**：基于 Netty 状态机解码器，支持 `AA 55` 帧头同步、半包/粘包处理、MODBUS CRC16 校验。
- **实时监控与告警**：WebSocket 实时推送温湿度曲线、在线状态与阈值/离线告警，支持 CSV 历史数据导出。
- **独立设备模拟器**：内置 Python MQTT 与 TCP 模拟器，开箱即测。

## 技术栈
- **后端**：JDK 21, Spring Boot 3.3.9, MyBatis-Plus 3.5.9, Netty, Eclipse Paho, SpringDoc OpenAPI
- **前端**：Vue 3, TypeScript, Vite, Element Plus, ECharts, Pinia
- **基础设施**：MySQL 8, Redis 7, EMQX 5.8, Nginx, Docker Compose

## 快速部署
```bash
cp .env.example .env
# 按需修改 .env 中的密码与端口
docker compose up -d --build
```
访问地址：`http://localhost`（API 文档：`http://localhost:8080/swagger-ui.html`）

## 运行 Python 设备模拟器
```bash
cd simulator
pip install -r requirements.txt
python mqtt_simulator.py --product <productKey> --device-key <deviceKey> --device-secret <secret>
python tcp_simulator.py --device-num <deviceNum> --device-key <deviceKey> --device-secret <secret>
```

## TCP 二进制协议 V1 帧格式
| 字段 | 长度 | 字节序 | 说明 |
|---|---:|---|---|
| 帧头 | 2B | 固定 | `AA 55` |
| 版本 | 1B | - | `01` |
| 命令 | 1B | - | `0x01` 认证 / `0x02` 心跳 / `0x03` 上报 / `0x8X` ACK |
| Payload 长度 | 2B | 大端 | N |
| Device ID | 4B | 大端 | 对应设备 `device_num` |
| Sequence | 2B | 大端 | 消息序列号 |
| Payload | N | UTF-8 | JSON 数据 |
| CRC16 | 2B | 小端 | 标准 MODBUS CRC16（校验范围：版本至 Payload 结束） |

## 许可证
Apache License 2.0
