import argparse
import json
import random
import signal
import sys
import time
import yaml
import paho.mqtt.client as mqtt


def load_config(path: str) -> dict:
    try:
        with open(path, "r", encoding="utf-8") as f:
            return yaml.safe_load(f) or {}
    except FileNotFoundError:
        return {}


def main():
    parser = argparse.ArgumentParser(description="OpenIoT Hub MQTT Device Simulator")
    parser.add_argument("--config", default="config.yaml", help="Path to config.yaml")
    parser.add_argument("--host", help="MQTT broker host")
    parser.add_argument("--port", type=int, help="MQTT broker port")
    parser.add_argument("--product", help="Product key")
    parser.add_argument("--device-key", help="Device key")
    parser.add_argument("--device-secret", help="Device secret")
    parser.add_argument("--interval", type=float, help="Publish interval in seconds")
    parser.add_argument("--count", type=int, default=0, help="Number of messages to send (0 = infinite)")
    args = parser.parse_args()

    cfg = load_config(args.config).get("mqtt", {})
    host = args.host or cfg.get("host", "127.0.0.1")
    port = args.port or int(cfg.get("port", 1883))
    product_key = args.product or cfg.get("product_key", "sht30_sensor")
    device_key = args.device_key or cfg.get("device_key", "sensor001")
    device_secret = args.device_secret or cfg.get("device_secret", "")
    interval = args.interval or float(cfg.get("interval_seconds", 3))

    topic = f"iot/{product_key}/{device_key}/property/post"
    running = True

    def stop_handler(_sig, _frame):
        nonlocal running
        running = False

    signal.signal(signal.SIGINT, stop_handler)
    signal.signal(signal.SIGTERM, stop_handler)

    client = mqtt.Client(mqtt.CallbackAPIVersion.VERSION2, client_id=device_key)
    client.username_pw_set(device_key, device_secret)
    client.reconnect_delay_set(min_delay=1, max_delay=15)

    def on_connect(_c, _userdata, _flags, reason_code, _properties=None):
        print(f"[MQTT] Connected to {host}:{port} rc={reason_code}")

    def on_disconnect(_c, _userdata, _flags, reason_code, _properties=None):
        print(f"[MQTT] Disconnected rc={reason_code}")

    client.on_connect = on_connect
    client.on_disconnect = on_disconnect

    client.connect(host, port, keepalive=30)
    client.loop_start()

    seq = 1
    temp = 24.5
    humi = 48.0
    sent = 0

    try:
        while running:
            temp = round(max(10.0, min(45.0, temp + random.uniform(-0.6, 0.6))), 2)
            humi = round(max(20.0, min(90.0, humi + random.uniform(-1.5, 1.5))), 2)
            payload = {
                "deviceId": device_key,
                "timestamp": int(time.time()),
                "sequence": seq,
                "properties": {
                    "temperature": temp,
                    "humidity": humi,
                },
            }
            info = client.publish(topic, json.dumps(payload), qos=1)
            info.wait_for_publish(timeout=5)
            print(f"[MQTT] Published seq={seq} -> {topic}: temp={temp}, humi={humi}")
            seq += 1
            sent += 1
            if args.count > 0 and sent >= args.count:
                break
            time.sleep(interval)
    finally:
        client.loop_stop()
        client.disconnect()
        print("[MQTT] Simulator stopped.")


if __name__ == "__main__":
    main()
