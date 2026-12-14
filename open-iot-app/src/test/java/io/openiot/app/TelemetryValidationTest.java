package io.openiot.app;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.openiot.common.exception.BizException;
import io.openiot.core.dto.DeviceCreateReq;
import io.openiot.core.dto.DeviceVO;
import io.openiot.core.dto.ProductCreateReq;
import io.openiot.core.dto.TelemetryReportReq;
import io.openiot.core.entity.IotProduct;
import io.openiot.core.service.DeviceService;
import io.openiot.core.service.ProductService;
import io.openiot.core.service.TelemetryService;
import io.openiot.protocol.mqtt.MqttSubscriberService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class TelemetryValidationTest {

    @Autowired
    private ProductService productService;

    @Autowired
    private DeviceService deviceService;

    @Autowired
    private TelemetryService telemetryService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void invalidTelemetryAndBadMqttTopic_shouldBeRejectedSafely() {
        ProductCreateReq pReq = new ProductCreateReq();
        pReq.setProductName("校验测试产品");
        pReq.setProductKey("val_prod_01");
        pReq.setProtocolType("MQTT");
        IotProduct prod = productService.create(pReq);

        DeviceCreateReq dReq = new DeviceCreateReq();
        dReq.setDeviceName("校验测试设备");
        dReq.setDeviceKey("val_dev_01");
        dReq.setProductId(prod.getId());
        DeviceVO dev = deviceService.create(dReq);

        // 1. 非法数值类型应抛出业务异常
        TelemetryReportReq badTypeReq = new TelemetryReportReq();
        badTypeReq.setSequence(1L);
        badTypeReq.setProperties(Map.of("temperature", "not_a_number"));
        assertThatThrownBy(() -> telemetryService.ingestByDeviceKey(dev.getDeviceKey(), badTypeReq))
                .isInstanceOf(BizException.class);

        // 2. 空 properties 应被拦截
        TelemetryReportReq emptyReq = new TelemetryReportReq();
        emptyReq.setSequence(2L);
        emptyReq.setProperties(Map.of());
        assertThatThrownBy(() -> telemetryService.ingestByDeviceKey(dev.getDeviceKey(), emptyReq))
                .isInstanceOf(BizException.class);

        // 3. 禁用设备不能上报有效数据
        deviceService.updateStatus(dev.getId(), 0);
        TelemetryReportReq validReq = new TelemetryReportReq();
        validReq.setSequence(3L);
        validReq.setProperties(Map.of("temperature", 25.0));
        assertThatThrownBy(() -> telemetryService.ingestByDeviceKey(dev.getDeviceKey(), validReq))
                .isInstanceOf(BizException.class);

        // 4. 非法 MQTT Topic 与损坏 JSON 不应崩溃订阅服务
        MqttSubscriberService subscriber = new MqttSubscriberService(telemetryService, objectMapper);
        subscriber.handleIncomingMessage("invalid/topic", "{}".getBytes(StandardCharsets.UTF_8));
        subscriber.handleIncomingMessage("iot/val_prod_01/val_dev_01/property/post",
                "{broken-json".getBytes(StandardCharsets.UTF_8));
        assertThat(telemetryService.latest(dev.getId(), 10)).isEmpty();
    }
}
