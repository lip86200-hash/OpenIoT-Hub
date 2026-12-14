# OpenIoT Hub

[![CI](https://github.com/lip86200-hash/OpenIoT-Hub/actions/workflows/ci.yml/badge.svg)](https://github.com/lip86200-hash/OpenIoT-Hub/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

[English](README.md) | **中文**

**OpenIoT Hub** 是一个轻量级、可自部署、开发者友好的开源物联网设备接入与管理平台。基于 Java 21、Spring Boot 3、Netty、EMQX 与 Vue 3 构建，打通从受限嵌入式设备（如 `STM32F103C8T6 + SHT30`）与标准 MQTT 设备到云端存储、告警引擎与实时可视化大盘的完整链路。

---

## 系统架构

```mermaid
flowchart LR
    subgraph Devices["端侧设备 / 模拟器"]
        D1["STM32 + SHT30 / TCP 模拟器"]
        D2["MQTT 设备 / MQTT 模拟器"]
    end
    subgraph Access["协议接入层 (open-iot-protocol)"]
        TCP["Netty TCP Server :9001\n(AA 55 二进制状态机)"]
        EMQX["EMQX 5.x :1883\n(HTTP Auth/ACL + Webhook)"]
        PAHO["Eclipse Paho 订阅"]
    end
    subgraph Core["核心业务层 (open-iot-core)"]
        SVC["设备 BCrypt 鉴权 | 遥测校验与去重 | 告警引擎"]
    end
    subgraph Storage["存储与推送"]
        MYSQL[("MySQL 8")]
        REDIS[("Redis 7")]
        WS["WebSocket /ws/realtime"]
    end
    WEB["Vue 3 + ECharts 管理后台"]

    D1 -->|"二进制帧 V1"| TCP
    D2 -->|"MQTT 3.1.1"| EMQX
    EMQX -->|"HTTP 回调"| Core
    EMQX -->|"Topic 订阅"| PAHO
    TCP --> Core
    PAHO --> Core
    Core --> MYSQL
    Core --> REDIS
    Core --> WS
    WS -->|"实时曲线与告警"| WEB
```

深入文档：
* [系统架构设计](docs/architecture.md)
* [自定义 TCP 二进制协议 V1 规范](docs/tcp-protocol-v1.md)（含帧格式、字节序、MODBUS CRC16 算法与 HEX 报文示例）
* [数据库设计文档](docs/database-design.md)
* [STM32 + SHT30 接入与端到端演示指南](docs/hardware-stm32-demo.md)

---

## 功能状态

| 模块 | 功能描述 | 状态 |
|---|---|---|
| 认证与安全 | JWT 登录、用户密码与设备密钥 BCrypt 哈希、Swagger API 文档 | 已完成 |
| 产品与设备 | 产品 CRUD、设备注册（分配 4 字节 `device_num`）、动态启用/禁用 | 已完成 |
| MQTT 接入 | EMQX HTTP 动态认证/ACL、上下线 Webhook、Paho 订阅入库与去重 | 已完成 |
| TCP 二进制接入 | Netty 状态机解码器（`AA 55` 同步、半包/粘包、MODBUS CRC16 小端） | 已完成 |
| 数据与告警 | 阈值/离线告警规则、确认与恢复、历史分页查询、CSV 导出 | 已完成 |
| 实时监控后台 | Vue 3 + TypeScript + Element Plus + ECharts + WebSocket 实时曲线 | 已完成 |
| 硬件与时序扩展 | STM32 实物固件联调示例、TDengine 时序存储适配器 | 规划中 (V1.1) |

---

## 技术栈

* **后端**：JDK 21, Spring Boot 3.3.9, MyBatis-Plus 3.5.9, Netty, Eclipse Paho, Spring Security, JJWT, SpringDoc OpenAPI
* **前端**：Vue 3, TypeScript, Vite, Element Plus, ECharts, Pinia, Axios
* **基础设施**：MySQL 8.0, Redis 7, EMQX 5.8.8, Nginx, Docker Compose, GitHub Actions

---

## 部署步骤

```bash
cp .env.example .env
# 按需修改 .env 中的数据库密码与管理员初始密码
docker compose up -d --build
```

* Web 管理后台：`http://localhost`
* API 文档：`http://localhost:8080/swagger-ui.html`

---

## 完整端到端演示链路

`模拟设备发送数据 → MQTT/TCP 接入 → 后端解析校验 → MySQL 存储 & 告警触发 → Web 页面实时展示`

```bash
# 1. 安装 Python 模拟器依赖
pip install -r simulator/requirements.txt

# 2. 运行一键端到端演示（自动登录、创建产品与设备、配置告警规则、TCP 模拟器上报并校验入库）
python scripts/demo_e2e.py
```

也可单独运行模拟器进行长连接压测或调试：

```bash
python simulator/mqtt_simulator.py --product <productKey> --device-key <deviceKey> --device-secret <secret>
python simulator/tcp_simulator.py --device-num <deviceNum> --device-key <deviceKey> --device-secret <secret>
```

---

## 运行截图

### 监控大盘与实时温湿度曲线
![监控大盘](docs/images/dashboard.png)

### 设备管理与接入凭据
![设备管理](docs/images/devices.png)

---

## 贡献与维护规范

欢迎通过 [Issues](../../issues) 提交 Bug 反馈或功能建议，提交代码前请阅读 [CONTRIBUTING.md](CONTRIBUTING.md) 并确保 `mvn test` 与 `npm run build` 全部通过。版本变更记录见 [CHANGELOG.md](CHANGELOG.md)。

## 许可证

[Apache License 2.0](LICENSE)
