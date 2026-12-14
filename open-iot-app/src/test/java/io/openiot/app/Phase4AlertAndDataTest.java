package io.openiot.app;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.openiot.core.dto.DeviceCreateReq;
import io.openiot.core.dto.DeviceVO;
import io.openiot.core.dto.ProductCreateReq;
import io.openiot.core.dto.TelemetryReportReq;
import io.openiot.core.entity.IotProduct;
import io.openiot.core.service.DeviceService;
import io.openiot.core.service.ProductService;
import io.openiot.core.service.TelemetryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase4AlertAndDataTest {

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
    void alertTriggerAckResolveAndCsvExport_shouldWork() throws Exception {
        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "admin",
                                "password", "TestAdminPassword123"))))
                .andExpect(status().isOk())
                .andReturn();
        String token = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .path("data").path("token").asText();

        ProductCreateReq pReq = new ProductCreateReq();
        pReq.setProductName("告警测试产品");
        pReq.setProductKey("alert_prod_01");
        pReq.setProtocolType("TCP");
        IotProduct prod = productService.create(pReq);

        DeviceCreateReq dReq = new DeviceCreateReq();
        dReq.setDeviceName("告警测试设备");
        dReq.setDeviceKey("alert_dev_01");
        dReq.setProductId(prod.getId());
        DeviceVO dev = deviceService.create(dReq);

        // 1. Create high temperature alert rule (> 30.0)
        mockMvc.perform(post("/api/v1/alerts/rules")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "ruleName", "高温告警",
                                "deviceId", dev.getId(),
                                "metric", "temperature",
                                "operator", "GT",
                                "threshold", 30.0,
                                "severity", "CRITICAL"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        // 2. Report normal temperature (24.0) -> no alert
        TelemetryReportReq normalReq = new TelemetryReportReq();
        normalReq.setDeviceId(dev.getDeviceKey());
        normalReq.setSequence(1L);
        normalReq.setTimestamp(1797250001L);
        normalReq.setProperties(Map.of("temperature", 24.0, "humidity", 50.0));
        telemetryService.ingestByDeviceKey(dev.getDeviceKey(), normalReq);

        // 3. Report high temperature (32.5) -> triggers 1 alert
        TelemetryReportReq highReq = new TelemetryReportReq();
        highReq.setDeviceId(dev.getDeviceKey());
        highReq.setSequence(2L);
        highReq.setTimestamp(1797250005L);
        highReq.setProperties(Map.of("temperature", 32.5, "humidity", 55.0));
        telemetryService.ingestByDeviceKey(dev.getDeviceKey(), highReq);

        MvcResult alertsRes = mockMvc.perform(get("/api/v1/alerts/records?deviceId=" + dev.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].status").value("OPEN"))
                .andReturn();

        long alertId = objectMapper.readTree(alertsRes.getResponse().getContentAsString())
                .path("data").path("records").get(0).path("id").asLong();

        // 4. Ack and Resolve alert
        mockMvc.perform(post("/api/v1/alerts/records/" + alertId + "/ack")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACKED"));

        mockMvc.perform(post("/api/v1/alerts/records/" + alertId + "/resolve")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"));

        // 5. History query & CSV export
        mockMvc.perform(get("/api/v1/telemetry/history?deviceId=" + dev.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2));

        MvcResult csvRes = mockMvc.perform(get("/api/v1/telemetry/export?deviceId=" + dev.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        String csv = csvRes.getResponse().getContentAsString();
        assertThat(csv).contains("id,device_id,sequence,timestamp,temperature,humidity,properties_json");
        assertThat(csv).contains("32.50");
    }
}
