import json
import os
import subprocess
import sys
import urllib.request


BASE_URL = os.environ.get("OPENIOT_URL", "http://127.0.0.1:8080")
USERNAME = os.environ.get("ADMIN_USERNAME", "admin")
PASSWORD = os.environ.get("ADMIN_PASSWORD", "OpenIoT@2026")
TCP_PORT = int(os.environ.get("TCP_SERVER_PORT", "9001"))


def request_json(method: str, path: str, data=None, token: str | None = None):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    body = json.dumps(data).encode("utf-8") if data is not None else None
    req = urllib.request.Request(f"{BASE_URL}{path}", data=body, headers=headers, method=method)
    with urllib.request.urlopen(req, timeout=10) as resp:
        return json.loads(resp.read().decode("utf-8"))


def main():
    print("[1/5] 登录管理后台...")
    login = request_json("POST", "/api/v1/auth/login", {"username": USERNAME, "password": PASSWORD})
    token = login["data"]["token"]

    print("[2/5] 创建演示产品 & 注册 TCP 传感器设备...")
    prod = request_json("POST", "/api/v1/products", {
        "productName": "SHT30 温湿度节点",
        "protocolType": "TCP",
        "description": "E2E 演示产品"
    }, token)["data"]

    dev = request_json("POST", "/api/v1/devices", {
        "deviceName": "STM32-SHT30-Demo",
        "productId": prod["id"],
        "protocolType": "TCP"
    }, token)["data"]
    print(f"    -> deviceKey={dev['deviceKey']}, deviceNum={dev['deviceNum']}")

    print("[3/5] 配置低温/高温告警规则 (temperature > 24.0)...")
    request_json("POST", "/api/v1/alerts/rules", {
        "ruleName": "演示温度阈值告警",
        "deviceId": dev["id"],
        "metric": "temperature",
        "operator": "GT",
        "threshold": 24.0,
        "severity": "WARNING"
    }, token)

    print("[4/5] 启动 Python TCP 二进制模拟器发送 3 条真实遥测...")
    sim_path = os.path.join(os.path.dirname(__file__), "..", "simulator", "tcp_simulator.py")
    subprocess.check_call([
        sys.executable, sim_path,
        "--host", "127.0.0.1",
        "--port", str(TCP_PORT),
        "--device-num", str(dev["deviceNum"]),
        "--device-key", dev["deviceKey"],
        "--device-secret", dev["deviceSecret"],
        "--count", "3",
        "--interval", "0.5"
    ])

    print("[5/5] 查询入库历史数据与告警记录...")
    hist = request_json("GET", f"/api/v1/telemetry/history?deviceId={dev['id']}", token=token)["data"]
    alerts = request_json("GET", f"/api/v1/alerts/records?deviceId={dev['id']}", token=token)["data"]
    print(f"    -> 已入库遥测条数: {hist['total']}, 已触发告警条数: {alerts['total']}")
    print("演示链路验收完成！请访问 Web 后台查看实时曲线与历史数据。")


if __name__ == "__main__":
    main()
