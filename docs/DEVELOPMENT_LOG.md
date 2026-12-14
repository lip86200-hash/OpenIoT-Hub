# OpenIoT Hub 开发日志

## 2026-12-14
- **Phase 0**：完成环境搭建（JDK 21、Maven 3.9.9、Git）、4 模块 Maven 骨架、Vue 3 前端初始化与数据库设计。
- **Phase 1**：完成管理员初始化、JWT 登录、产品与设备 CRUD、BCrypt 设备密钥哈希与认证接口，集成测试通过。
- **Phase 2**：完成 EMQX HTTP Auth/ACL/Webhook 回调、Paho 订阅入库及 Python MQTT 模拟器，集成测试通过。
- **Phase 3**：完成 Netty TCP 二进制协议 V1 编解码器（`AA 55` 帧头同步、半包/粘包、MODBUS CRC16 小端）及 Python TCP 模拟器，协议测试通过。
- **Phase 4**：完成告警规则引擎、历史数据分页与 CSV 导出、监控大盘及 WebSocket 实时推送，集成测试通过。
- **Phase 5**：完成登录、大盘实时曲线、产品、设备、历史数据、告警管理 6 个核心页面，`vue-tsc` + `vite build` 通过。
- **Phase 6**：完成 Docker Compose 编排、GitHub Actions CI、中英文 README，并通过真实 MySQL + Netty + Python 模拟器端到端联调。
