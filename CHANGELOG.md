# Changelog

## [1.0.1] - 2026-12-14
### Added
- Expanded automated tests for TCP invalid version/oversized payload recovery, MODBUS CRC16 standard vector, telemetry validation, and malformed MQTT payload handling (`mvn test`: 7/7 passing).
- Added [architecture.md](docs/architecture.md), [tcp-protocol-v1.md](docs/tcp-protocol-v1.md) (with verified HEX frames), and [hardware-stm32-demo.md](docs/hardware-stm32-demo.md).
- Added end-to-end demo script [demo_e2e.py](scripts/demo_e2e.py) and live Web UI screenshots in `docs/images/`.
- Added GitHub Issue/PR templates and upgraded bilingual READMEs.

## [1.0.0] - 2026-12-14
### Added
- Maven 4-module architecture (`open-iot-common`, `open-iot-core`, `open-iot-protocol`, `open-iot-app`).
- JWT authentication, product & device management, and BCrypt device secret hashing.
- EMQX 5.x HTTP Auth/ACL/Webhook integration and Eclipse Paho telemetry ingestion.
- Netty custom TCP binary protocol V1 (`AA 55`, MODBUS CRC16 LE, half/sticky packet handling).
- Alert engine, CSV export, and WebSocket real-time push.
- Vue 3 + TypeScript + Element Plus + ECharts admin console.
- Python MQTT & TCP simulators and Docker Compose deployment.
