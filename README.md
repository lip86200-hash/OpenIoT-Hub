# OpenIoT Hub

[![CI](https://github.com/lip86200-hash/OpenIoT-Hub/actions/workflows/ci.yml/badge.svg)](https://github.com/lip86200-hash/OpenIoT-Hub/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.9-brightgreen.svg)](https://spring.io/projects/spring-boot)

**English** | [中文](README_CN.md)

**OpenIoT Hub** is a lightweight, self-hostable, developer-friendly open-source IoT device access and management platform built with Java 21, Spring Boot 3, Netty, EMQX, and Vue 3. It bridges resource-constrained microcontrollers (such as `STM32F103C8T6 + SHT30`) and standard MQTT devices to a unified real-time telemetry, alerting, and visualization backend.

---

## Architecture

```mermaid
flowchart LR
    subgraph Devices["Devices / Simulators"]
        D1["STM32 + SHT30 / TCP Simulator"]
        D2["MQTT Device / MQTT Simulator"]
    end
    subgraph Access["Protocol Layer (open-iot-protocol)"]
        TCP["Netty TCP Server :9001\n(AA 55 Binary State Machine)"]
        EMQX["EMQX 5.x :1883\n(HTTP Auth/ACL + Webhook)"]
        PAHO["Eclipse Paho Subscriber"]
    end
    subgraph Core["Core Services (open-iot-core)"]
        SVC["Device Auth (BCrypt) | Telemetry Validation | Alert Engine"]
    end
    subgraph Storage["Storage & Streaming"]
        MYSQL[("MySQL 8")]
        REDIS[("Redis 7")]
        WS["WebSocket /ws/realtime"]
    end
    WEB["Vue 3 + ECharts Console"]

    D1 -->|"Binary Frame V1"| TCP
    D2 -->|"MQTT 3.1.1"| EMQX
    EMQX -->|"HTTP Auth/ACL/Webhook"| Core
    EMQX -->|"Topic Subscribe"| PAHO
    TCP --> Core
    PAHO --> Core
    Core --> MYSQL
    Core --> REDIS
    Core --> WS
    WS -->|"Live Chart & Alerts"| WEB
```

Further documentation:
* [System Architecture](docs/architecture.md)
* [TCP Binary Protocol V1 Specification](docs/tcp-protocol-v1.md)
* [Database Design](docs/database-design.md)
* [STM32 + SHT30 Hardware & E2E Demo Guide](docs/hardware-stm32-demo.md)

---

## Feature Status

| Module | Feature | Status |
|---|---|---|
| Auth & Security | JWT login, BCrypt password & device secret hashing, SpringDoc OpenAPI | Implemented |
| Product & Device | Product CRUD, device registration with 4-byte `device_num`, dynamic enable/disable | Implemented |
| MQTT Ingestion | EMQX HTTP Auth/ACL, presence Webhook, Paho subscriber & deduplication | Implemented |
| TCP Binary Protocol | Netty state-machine decoder (`AA 55`, half/sticky packet, MODBUS CRC16 LE) | Implemented |
| Alerting & Data | Threshold & offline alert rules, ack/resolve workflow, history pagination, CSV export | Implemented |
| Real-Time UI | Vue 3 + TypeScript + Element Plus + ECharts live curve via WebSocket | Implemented |
| Hardware & TSDB | Direct STM32F103C8T6 + SHT30 UART demo, TDengine adapter | Planned (V1.1) |

---

## Tech Stack

* **Backend**: JDK 21, Spring Boot 3.3.9, MyBatis-Plus 3.5.9, Netty, Eclipse Paho, Spring Security, JJWT, SpringDoc OpenAPI
* **Frontend**: Vue 3, TypeScript, Vite, Element Plus, ECharts, Pinia, Axios
* **Infrastructure**: MySQL 8.0, Redis 7, EMQX 5.8.8, Nginx, Docker Compose, GitHub Actions

---

## Quick Deployment

```bash
cp .env.example .env
# Edit .env to customize database/admin passwords if needed
docker compose up -d --build
```

* Web Console: `http://localhost`
* Swagger API Docs: `http://localhost:8080/swagger-ui.html`

---

## End-to-End Demo Pipeline

Run the full pipeline (`Simulator -> TCP/MQTT -> Backend Parsing -> MySQL Storage -> Alerting -> Web UI`):

```bash
# 1. Install simulator dependencies
pip install -r simulator/requirements.txt

# 2. Run the automated E2E demo (creates product/device, sets alert rule, runs TCP simulator, verifies DB)
python scripts/demo_e2e.py
```

Or run the standalone simulators directly:

```bash
# MQTT simulator
python simulator/mqtt_simulator.py --product <productKey> --device-key <deviceKey> --device-secret <secret>

# TCP binary protocol V1 simulator
python simulator/tcp_simulator.py --device-num <deviceNum> --device-key <deviceKey> --device-secret <secret>
```

---

## Screenshots

### Real-Time Monitoring & Alert Dashboard
![Dashboard](docs/images/dashboard.png)

### Device Management & Protocol Credentials
![Devices](docs/images/devices.png)

---

## Contributing

Contributions are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) and open an Issue or Pull Request using the repository templates.

## License

[Apache License 2.0](LICENSE)
