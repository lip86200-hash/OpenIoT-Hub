package io.openiot.protocol.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.openiot.core.dto.TelemetryReportReq;
import io.openiot.core.service.TelemetryService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.*;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "openiot.mqtt.enabled", havingValue = "true", matchIfMissing = true)
public class MqttSubscriberService {

    private static final String TELEMETRY_TOPIC_FILTER = "iot/+/+/property/post";

    private final TelemetryService telemetryService;
    private final ObjectMapper objectMapper;

    @Value("${openiot.mqtt.broker-url:tcp://127.0.0.1:1883}")
    private String brokerUrl;

    @Value("${openiot.mqtt.client-id:open-iot-hub-server}")
    private String clientId;

    @Value("${openiot.mqtt.webhook-secret:OpenIoT_Hook_Secret_2026}")
    private String serverPassword;

    private MqttClient client;
    private final ScheduledExecutorService reconnectExecutor = Executors.newSingleThreadScheduledExecutor();

    @PostConstruct
    public void start() {
        reconnectExecutor.execute(this::connectWithRetry);
    }

    private void connectWithRetry() {
        try {
            if (client == null) {
                client = new MqttClient(brokerUrl, clientId, new MemoryPersistence());
                client.setCallback(new MqttCallbackExtended() {
                    @Override
                    public void connectComplete(boolean reconnect, String serverURI) {
                        log.info("MQTT connected to {} (reconnect={})", serverURI, reconnect);
                        subscribeTelemetry();
                    }

                    @Override
                    public void connectionLost(Throwable cause) {
                        log.warn("MQTT connection lost: {}", cause == null ? "unknown" : cause.getMessage());
                    }

                    @Override
                    public void messageArrived(String topic, MqttMessage message) {
                        handleIncomingMessage(topic, message.getPayload());
                    }

                    @Override
                    public void deliveryComplete(IMqttDeliveryToken token) {
                    }
                });
            }
            if (!client.isConnected()) {
                MqttConnectOptions options = new MqttConnectOptions();
                options.setAutomaticReconnect(true);
                options.setCleanSession(true);
                options.setUserName(clientId);
                options.setPassword(serverPassword.toCharArray());
                options.setConnectionTimeout(10);
                options.setKeepAliveInterval(30);
                client.connect(options);
                subscribeTelemetry();
            }
        } catch (Exception ex) {
            log.warn("MQTT connect failed ({}), retrying in 5s", ex.getMessage());
            reconnectExecutor.schedule(this::connectWithRetry, 5, TimeUnit.SECONDS);
        }
    }

    private void subscribeTelemetry() {
        try {
            if (client != null && client.isConnected()) {
                client.subscribe(TELEMETRY_TOPIC_FILTER, 1);
                log.info("Subscribed to MQTT topic: {}", TELEMETRY_TOPIC_FILTER);
            }
        } catch (MqttException ex) {
            log.error("Failed to subscribe MQTT topic", ex);
        }
    }

    public void handleIncomingMessage(String topic, byte[] payload) {
        try {
            String[] parts = topic.split("/");
            if (parts.length != 5 || !"iot".equals(parts[0]) || !"property".equals(parts[3]) || !"post".equals(parts[4])) {
                log.warn("Ignored unexpected MQTT topic: {}", topic);
                return;
            }
            String deviceKey = parts[2];
            String json = new String(payload, StandardCharsets.UTF_8);
            TelemetryReportReq req = objectMapper.readValue(json, TelemetryReportReq.class);
            telemetryService.ingestByDeviceKey(deviceKey, req);
        } catch (Exception ex) {
            log.warn("Failed to process MQTT message on topic={}: {}", topic, ex.getMessage());
        }
    }

    @PreDestroy
    public void stop() {
        reconnectExecutor.shutdownNow();
        if (client != null) {
            try {
                if (client.isConnected()) {
                    client.disconnect();
                }
                client.close();
            } catch (MqttException ignored) {
            }
        }
    }
}
