import argparse
import json
import random
import socket
import struct
import time
import yaml


def crc16_modbus(data: bytes) -> int:
    crc = 0xFFFF
    for b in data:
        crc ^= b
        for _ in range(8):
            if crc & 1:
                crc = (crc >> 1) ^ 0xA001
            else:
                crc >>= 1
    return crc & 0xFFFF


def build_frame(cmd: int, device_num: int, seq: int, payload: bytes) -> bytes:
    body = struct.pack(">BBHIH", 0x01, cmd, len(payload), device_num, seq & 0xFFFF) + payload
    crc = crc16_modbus(body)
    return b"\xAA\x55" + body + struct.pack("<H", crc)


def recv_ack(sock: socket.socket) -> str:
    header = sock.recv(12)
    if len(header) < 12 or header[:2] != b"\xAA\x55":
        return "invalid_header"
    _, cmd, plen, _, seq = struct.unpack(">BBHIH", header[2:])
    rest = sock.recv(plen + 2)
    payload = rest[:plen].decode("utf-8", errors="ignore")
    return f"cmd=0x{cmd:02X}, seq={seq}, payload={payload}"


def load_config(path: str) -> dict:
    try:
        with open(path, "r", encoding="utf-8") as f:
            return yaml.safe_load(f) or {}
    except FileNotFoundError:
        return {}


def main():
    parser = argparse.ArgumentParser(description="OpenIoT Hub TCP Binary Protocol V1 Simulator")
    parser.add_argument("--config", default="config.yaml")
    parser.add_argument("--host")
    parser.add_argument("--port", type=int)
    parser.add_argument("--device-num", type=int)
    parser.add_argument("--device-key")
    parser.add_argument("--device-secret")
    parser.add_argument("--interval", type=float)
    parser.add_argument("--count", type=int, default=0)
    args = parser.parse_args()

    cfg = load_config(args.config).get("tcp", {})
    host = args.host or cfg.get("host", "127.0.0.1")
    port = args.port or int(cfg.get("port", 9001))
    device_num = args.device_num or int(cfg.get("device_num", 100001))
    device_key = args.device_key or cfg.get("device_key", "sensor002")
    device_secret = args.device_secret or cfg.get("device_secret", "")
    interval = args.interval or float(cfg.get("interval_seconds", 3))

    seq = 1
    temp = 25.0
    humi = 50.0
    sent = 0

    with socket.create_connection((host, port), timeout=10) as sock:
        auth_payload = json.dumps({
            "deviceKey": device_key,
            "deviceSecret": device_secret,
        }).encode("utf-8")
        sock.sendall(build_frame(0x01, device_num, seq, auth_payload))
        print("[TCP] Auth ACK:", recv_ack(sock))
        seq += 1

        while True:
            temp = round(max(10.0, min(45.0, temp + random.uniform(-0.5, 0.5))), 2)
            humi = round(max(20.0, min(90.0, humi + random.uniform(-1.5, 1.5))), 2)
            telemetry_payload = json.dumps({
                "deviceId": device_key,
                "timestamp": int(time.time()),
                "sequence": seq,
                "properties": {"temperature": temp, "humidity": humi},
            }).encode("utf-8")
            sock.sendall(build_frame(0x03, device_num, seq, telemetry_payload))
            print(f"[TCP] Sent seq={seq} temp={temp}, humi={humi} | ACK:", recv_ack(sock))
            seq += 1
            sent += 1
            if args.count > 0 and sent >= args.count:
                break
            time.sleep(interval)


if __name__ == "__main__":
    main()
