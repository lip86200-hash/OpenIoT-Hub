# OpenIoT Hub

**English** | [中文](README_CN.md)

A lightweight, self-hostable, developer-friendly open-source IoT device access and management platform.

## Features
- **Product & Device Management**: Product catalog, device registration with 4-byte `device_num`, BCrypt secret hashing, and dynamic enable/disable control.
- **Dual Protocol Ingestion**:
  - **MQTT 3.1.1**: EMQX 5.x with HTTP Auth/ACL, presence Webhooks, and Eclipse Paho ingestion.
  - **Custom TCP Binary Protocol V1**: Netty state-machine decoder supporting `AA 55` sync, half/sticky-packet handling, and MODBUS CRC16 verification.
- **Real-Time Monitoring & Alerts**: WebSocket streaming, threshold & offline alerts, and CSV telemetry export.
- **Python Simulators**: Ready-to-run MQTT and TCP device simulators under `simulator/`.

## Quick Start
```bash
cp .env.example .env
docker compose up -d --build
```
Web UI: `http://localhost` | Swagger API Docs: `http://localhost:8080/swagger-ui.html`

## License
Apache License 2.0
