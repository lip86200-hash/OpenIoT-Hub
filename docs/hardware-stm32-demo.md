# STM32 + SHT30 真实设备接入与模拟器演示指南

## 1. 演示方案说明

OpenIoT Hub 的自定义 TCP 二进制协议 V1（端口 `9001`）专为资源受限的 MCU（如 `STM32F103C8T6`）设计：固定 `AA 55` 帧头、4 字节整型设备编号（无需在 MCU 端拼接复杂长 UUID）、标准 MODBUS CRC16 校验。

* **无硬件时**：可直接使用 `simulator/mqtt_simulator.py` 或 `simulator/tcp_simulator.py` 进行完整协议级联调。
* **有硬件时**：支持 `STM32F103C8T6 + SHT30` 通过 UART 透传模块（如 ESP8266/ESP-01S 或 W5500/USR-TCP232）接入平台 TCP `:9001`。

## 2. STM32F103C8T6 C 语言参考组帧代码

```c
#include <stdint.h>
#include <string.h>

uint16_t crc16_modbus(const uint8_t *buf, uint16_t len) {
    uint16_t crc = 0xFFFF;
    for (uint16_t i = 0; i < len; i++) {
        crc ^= buf[i];
        for (uint8_t j = 0; j < 8; j++) {
            if (crc & 0x0001) crc = (crc >> 1) ^ 0xA001;
            else crc >>= 1;
        }
    }
    return crc;
}

/**
 * 打包 TCP V1 协议帧 (返回总字节长度)
 * payload 为 JSON 字符串，例如 {"properties":{"temperature":24.8,"humidity":46.5}}
 */
uint16_t pack_openiot_frame(uint8_t *out, uint8_t cmd, uint32_t device_num,
                            uint16_t seq, const uint8_t *payload, uint16_t plen) {
    out[0] = 0xAA;
    out[1] = 0x55;
    out[2] = 0x01; // Version 1
    out[3] = cmd;
    out[4] = (uint8_t)(plen >> 8);
    out[5] = (uint8_t)(plen & 0xFF);
    out[6] = (uint8_t)(device_num >> 24);
    out[7] = (uint8_t)(device_num >> 16);
    out[8] = (uint8_t)(device_num >> 8);
    out[9] = (uint8_t)(device_num & 0xFF);
    out[10] = (uint8_t)(seq >> 8);
    out[11] = (uint8_t)(seq & 0xFF);
    if (plen > 0) {
        memcpy(&out[12], payload, plen);
    }
    // CRC 校验范围: Version(out[2]) 至 Payload 末尾
    uint16_t crc = crc16_modbus(&out[2], 10 + plen);
    out[12 + plen] = (uint8_t)(crc & 0xFF);      // 小端低字节在前
    out[13 + plen] = (uint8_t)((crc >> 8) & 0xFF);
    return 14 + plen;
}
```

## 3. 一键端到端联调脚本 (`scripts/demo_e2e.py`)

项目内置了自动化演示脚本，可在启动后端与数据库后一键完成：登录 → 创建产品 → 注册设备 → 配置高温告警规则 → 启动 TCP 模拟器上报 → 查询入库记录与触发告警。

```bash
python scripts/demo_e2e.py
```
