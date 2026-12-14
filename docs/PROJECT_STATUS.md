# OpenIoT Hub 项目状态

**当前阶段：** V1.0 全部交付完成 (Phase 0 - Phase 6)  
**最后更新：** 2026-12-14  

## 模块状态
| 模块 | 状态 | 说明 |
|---|---|---|
| `open-iot-common` | 已完成 | 统一响应、全局异常、BCrypt Bean |
| `open-iot-core` | 已完成 | 用户认证、产品/设备管理、遥测入库、告警引擎、监控大盘 |
| `open-iot-protocol` | 已完成 | EMQX Paho 订阅 + Netty 二进制协议 V1 服务端与编解码器 |
| `open-iot-app` | 已完成 | REST API、JWT 安全、EMQX 回调、WebSocket 实时推送、OpenAPI |
| `frontend` | 已完成 | Vue 3 + TypeScript + Element Plus + ECharts 管理后台 |
| `simulator` | 已完成 | Python MQTT & TCP 模拟器 |
| `deploy` | 已完成 | MySQL 初始化脚本、Backend/Nginx Dockerfile、Docker Compose |

## 测试与验收结果
- 后端单元测试与集成测试 (`mvn test`)：全部通过（0 失败，0 跳过）。
- 前端类型检查与构建 (`npm run build`)：通过。
- 端到端联调（Spring Boot + Docker MySQL 8 + Redis 7 + Netty 9001 + Python TCP 模拟器）：真实入库并查询验收通过。
