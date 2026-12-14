package io.openiot.app.controller;

import io.openiot.core.service.DeviceService;
import io.openiot.core.service.SessionService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/emqx")
@RequiredArgsConstructor
public class EmqxCallbackController {

    private final DeviceService deviceService;
    private final SessionService sessionService;

    @Value("${openiot.mqtt.client-id:open-iot-hub-server}")
    private String serverClientId;

    @Value("${openiot.mqtt.webhook-secret:OpenIoT_Hook_Secret_2026}")
    private String webhookSecret;

    @PostMapping("/auth")
    public Map<String, Object> auth(@RequestBody EmqxAuthReq req) {
        if (serverClientId.equals(req.getUsername()) && webhookSecret.equals(req.getPassword())) {
            return Map.of("result", "allow", "is_superuser", true);
        }
        try {
            deviceService.authenticate(req.getUsername(), req.getPassword());
            return Map.of("result", "allow", "is_superuser", false);
        } catch (Exception ex) {
            log.warn("EMQX auth denied for username={}: {}", req.getUsername(), ex.getMessage());
            return Map.of("result", "deny", "is_superuser", false);
        }
    }

    @PostMapping("/acl")
    public Map<String, Object> acl(@RequestBody EmqxAclReq req) {
        if (serverClientId.equals(req.getUsername())) {
            return Map.of("result", "allow");
        }
        String topic = req.getTopic();
        if (!StringUtils.hasText(topic) || !StringUtils.hasText(req.getUsername())) {
            return Map.of("result", "deny");
        }
        String[] parts = topic.split("/");
        boolean allowed = parts.length >= 4 && "iot".equals(parts[0]) && req.getUsername().equals(parts[2]);
        return Map.of("result", allowed ? "allow" : "deny");
    }

    @PostMapping("/webhook")
    public Map<String, Object> webhook(
            @RequestHeader(value = "X-Emqx-Secret", required = false) String secret,
            @RequestBody EmqxWebhookEvent event) {
        if (!webhookSecret.equals(secret)) {
            return Map.of("code", 403, "message", "invalid secret");
        }
        if (serverClientId.equals(event.getUsername())) {
            return Map.of("code", 0);
        }
        if ("client.connected".equals(event.getEvent())) {
            sessionService.onDeviceConnected(event.getUsername(), "MQTT", event.getPeername());
        } else if ("client.disconnected".equals(event.getEvent())) {
            sessionService.onDeviceDisconnected(event.getUsername());
        }
        return Map.of("code", 0);
    }

    @Data
    public static class EmqxAuthReq {
        private String clientid;
        private String username;
        private String password;
    }

    @Data
    public static class EmqxAclReq {
        private String username;
        private String topic;
        private String action;
    }

    @Data
    public static class EmqxWebhookEvent {
        private String event;
        private String clientid;
        private String username;
        private String peername;
    }
}
