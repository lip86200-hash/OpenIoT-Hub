package io.openiot.app;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.openiot.core.dto.DeviceCreateReq;
import io.openiot.core.dto.DeviceVO;
import io.openiot.core.dto.ProductCreateReq;
import io.openiot.core.entity.IotProduct;
import io.openiot.core.entity.IotTelemetry;
import io.openiot.core.service.DeviceService;
import io.openiot.core.service.ProductService;
import io.openiot.core.service.TelemetryService;
import io.openiot.protocol.mqtt.MqttSubscriberService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase2MqttTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductService productService;

    @Autowired
    private DeviceService deviceService;

    @Autowired
    private TelemetryService telemetryService;

    @Test
    void emqxAuthAclAndMqttIngest_shouldWork() throws Exception {
        ProductCreateReq pReq = new ProductCreateReq();
        pReq.setProductName("MQTT 传感器");
        pReq.setProductKey("mqtt_prod_01");
        pReq.setProtocolType("MQTT");
        IotProduct prod = productService.create(pReq);

        DeviceCreateReq dReq = new DeviceCreateReq();
        dReq.setDeviceName("MQTT 设备01");
        dReq.setDeviceKey("mqtt_dev_01");
        dReq.setProductId(prod.getId());
        DeviceVO dev = deviceService.create(dReq);

        // 1. EMQX HTTP auth allow
        mockMvc.perform(post("/api/v1/emqx/auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "clientid", "mqtt_dev_01",
                                "username", "mqtt_dev_01",
                                "password", dev.getDeviceSecret()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("allow"));

        // 2. EMQX HTTP auth deny on wrong secret
        mockMvc.perform(post("/api/v1/emqx/auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "clientid", "mqtt_dev_01",
                                "username", "mqtt_dev_01",
                                "password", "bad_secret"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("deny"));

        // 3. EMQX ACL allow own topic, deny other device topic
        mockMvc.perform(post("/api/v1/emqx/acl")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "mqtt_dev_01",
                                "topic", "iot/mqtt_prod_01/mqtt_dev_01/property/post",
                                "action", "publish"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("allow"));

        mockMvc.perform(post("/api/v1/emqx/acl")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "mqtt_dev_01",
                                "topic", "iot/mqtt_prod_01/other_dev/property/post",
                                "action", "publish"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("deny"));

        // 4. Direct MQTT message parsing and deduplication
        MqttSubscriberService subscriber = new MqttSubscriberService(telemetryService, objectMapper);
        String payload = """
                {
                  "deviceId": "mqtt_dev_01",
                  "timestamp": 1797250000,
                  "sequence": 1001,
                  "properties": {
                    "temperature": 24.83,
                    "humidity": 46.62
                  }
                }
                """;
        String topic = "iot/mqtt_prod_01/mqtt_dev_01/property/post";
        subscriber.handleIncomingMessage(topic, payload.getBytes(StandardCharsets.UTF_8));
        // Duplicate sequence at same timestamp should be skipped
        subscriber.handleIncomingMessage(topic, payload.getBytes(StandardCharsets.UTF_8));

        List<IotTelemetry> list = telemetryService.latest(dev.getId(), 10);
        assertThat(list).hasSize(1);
        assertThat(list.get(0).getTemperature()).isEqualByComparingTo("24.83");
        assertThat(list.get(0).getHumidity()).isEqualByComparingTo("46.62");
    }
}
