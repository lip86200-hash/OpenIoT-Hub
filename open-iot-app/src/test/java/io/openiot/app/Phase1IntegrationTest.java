package io.openiot.app;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
class Phase1IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullPhase1Flow_shouldSucceed() throws Exception {
        // 1. Unauthenticated request is rejected with 401
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isUnauthorized());

        // 2. Login as initialized admin
        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "admin",
                                "password", "TestAdminPassword123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginRes.getResponse().getContentAsString());
        String token = loginJson.path("data").path("token").asText();

        // 3. Create a product
        MvcResult prodRes = mockMvc.perform(post("/api/v1/products")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productName", "温湿度传感器",
                                "productKey", "sht30_sensor",
                                "protocolType", "MQTT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();

        long productId = objectMapper.readTree(prodRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();
        assertThat(productId).isPositive();

        // 4. Register a device (returns secret once)
        MvcResult devRes = mockMvc.perform(post("/api/v1/devices")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "deviceName", "实验室节点01",
                                "productId", productId,
                                "deviceKey", "sensor001"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.deviceSecret").isNotEmpty())
                .andExpect(jsonPath("$.data.deviceNum").isNumber())
                .andReturn();

        JsonNode devData = objectMapper.readTree(devRes.getResponse().getContentAsString()).path("data");
        long deviceId = devData.path("id").asLong();
        String secret = devData.path("deviceSecret").asText();

        // 5. Query device detail should NOT expose secret
        mockMvc.perform(get("/api/v1/devices/" + deviceId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deviceSecret").doesNotExist());

        // 6. Device auth succeeds with valid credentials
        mockMvc.perform(post("/api/v1/devices/authenticate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "deviceKey", "sensor001",
                                "deviceSecret", secret))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        // 7. Wrong secret fails
        mockMvc.perform(post("/api/v1/devices/authenticate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "deviceKey", "sensor001",
                                "deviceSecret", "wrong_secret"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(40101));

        // 8. Disable device and verify auth is blocked
        mockMvc.perform(patch("/api/v1/devices/" + deviceId + "/status?status=0")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(0));

        mockMvc.perform(post("/api/v1/devices/authenticate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "deviceKey", "sensor001",
                                "deviceSecret", secret))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(40301));
    }
}
