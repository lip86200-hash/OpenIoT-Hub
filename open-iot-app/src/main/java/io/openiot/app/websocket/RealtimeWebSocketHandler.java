package io.openiot.app.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.openiot.core.event.AlertTriggeredEvent;
import io.openiot.core.event.DeviceStatusChangedEvent;
import io.openiot.core.event.TelemetryIngestedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class RealtimeWebSocketHandler extends TextWebSocketHandler {

    private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();
    private final ObjectMapper objectMapper;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.add(session);
        log.debug("WebSocket connected: id={}, active={}", session.getId(), sessions.size());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session);
        log.debug("WebSocket disconnected: id={}, active={}", session.getId(), sessions.size());
    }

    @EventListener
    public void onTelemetry(TelemetryIngestedEvent event) {
        broadcast("telemetry", Map.of(
                "deviceId", event.getDevice().getId(),
                "deviceKey", event.getDevice().getDeviceKey(),
                "deviceName", event.getDevice().getDeviceName(),
                "telemetry", event.getTelemetry()
        ));
    }

    @EventListener
    public void onDeviceStatus(DeviceStatusChangedEvent event) {
        broadcast("device_status", Map.of(
                "deviceId", event.getDevice().getId(),
                "deviceKey", event.getDevice().getDeviceKey(),
                "online", event.isOnline()
        ));
    }

    @EventListener
    public void onAlert(AlertTriggeredEvent event) {
        broadcast("alert", Map.of(
                "deviceId", event.getDevice().getId(),
                "deviceKey", event.getDevice().getDeviceKey(),
                "alert", event.getAlertRecord()
        ));
    }

    public void broadcast(String type, Object data) {
        if (sessions.isEmpty()) {
            return;
        }
        try {
            String json = objectMapper.writeValueAsString(Map.of("type", type, "data", data));
            TextMessage message = new TextMessage(json);
            for (WebSocketSession session : sessions) {
                if (session.isOpen()) {
                    synchronized (session) {
                        session.sendMessage(message);
                    }
                }
            }
        } catch (IOException ex) {
            log.warn("WebSocket broadcast error: {}", ex.getMessage());
        }
    }
}
