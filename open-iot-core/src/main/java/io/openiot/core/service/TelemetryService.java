package io.openiot.core.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.openiot.common.exception.BizException;
import io.openiot.common.result.ErrorCode;
import io.openiot.core.dto.TelemetryReportReq;
import io.openiot.core.entity.IotDevice;
import io.openiot.core.entity.IotTelemetry;
import io.openiot.core.event.TelemetryIngestedEvent;
import io.openiot.core.mapper.IotTelemetryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class TelemetryService {

    private static final ZoneId ZONE_SHANGHAI = ZoneId.of("Asia/Shanghai");

    private final IotTelemetryMapper telemetryMapper;
    private final DeviceService deviceService;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    public IotTelemetry ingestByDeviceKey(String deviceKey, TelemetryReportReq req) {
        IotDevice device = deviceService.findByKey(deviceKey);
        if (device == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "设备不存在: " + deviceKey);
        }
        return ingest(device, req);
    }

    public IotTelemetry ingest(IotDevice device, TelemetryReportReq req) {
        if (device.getStatus() == null || device.getStatus() != 1) {
            throw new BizException(ErrorCode.DEVICE_DISABLED, "禁用设备不允许上报数据");
        }
        if (req.getProperties() == null || req.getProperties().isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "properties 不能为空");
        }

        LocalDateTime ts = parseTimestamp(req.getTimestamp());
        long seq = req.getSequence() == null ? 0L : Math.max(0L, req.getSequence());

        // 幂等去重：同设备同时间戳同非零序列号不重复入库
        if (seq > 0) {
            Long dup = telemetryMapper.selectCount(new LambdaQueryWrapper<IotTelemetry>()
                    .eq(IotTelemetry::getDeviceId, device.getId())
                    .eq(IotTelemetry::getSequence, seq)
                    .eq(IotTelemetry::getTs, ts));
            if (dup > 0) {
                log.debug("Duplicate telemetry skipped: deviceId={}, seq={}", device.getId(), seq);
                return null;
            }
        }

        BigDecimal temperature = extractNumber(req.getProperties(), "temperature");
        BigDecimal humidity = extractNumber(req.getProperties(), "humidity");
        String propsJson;
        try {
            propsJson = objectMapper.writeValueAsString(req.getProperties());
        } catch (Exception e) {
            throw new BizException(ErrorCode.BAD_REQUEST, "properties 序列化失败");
        }

        IotTelemetry telemetry = new IotTelemetry();
        telemetry.setDeviceId(device.getId());
        telemetry.setSequence(seq);
        telemetry.setTs(ts);
        telemetry.setTemperature(temperature);
        telemetry.setHumidity(humidity);
        telemetry.setPropertiesJson(propsJson);
        telemetryMapper.insert(telemetry);

        deviceService.markOnline(device.getId(), true);
        device.setOnlineStatus(1);
        device.setLastSeen(ts);

        eventPublisher.publishEvent(new TelemetryIngestedEvent(this, device, telemetry));
        return telemetry;
    }

    public Page<IotTelemetry> queryHistory(Long deviceId, LocalDateTime start, LocalDateTime end, int pageNum, int pageSize) {
        LambdaQueryWrapper<IotTelemetry> qw = new LambdaQueryWrapper<>();
        if (deviceId != null) {
            qw.eq(IotTelemetry::getDeviceId, deviceId);
        }
        if (start != null) {
            qw.ge(IotTelemetry::getTs, start);
        }
        if (end != null) {
            qw.le(IotTelemetry::getTs, end);
        }
        qw.orderByDesc(IotTelemetry::getTs).orderByDesc(IotTelemetry::getId);
        return telemetryMapper.selectPage(new Page<>(pageNum, pageSize), qw);
    }

    public List<IotTelemetry> latest(Long deviceId, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 200);
        return telemetryMapper.selectList(new LambdaQueryWrapper<IotTelemetry>()
                .eq(deviceId != null, IotTelemetry::getDeviceId, deviceId)
                .orderByDesc(IotTelemetry::getTs)
                .orderByDesc(IotTelemetry::getId)
                .last("LIMIT " + safeLimit));
    }

    private LocalDateTime parseTimestamp(Long timestamp) {
        if (timestamp == null || timestamp <= 0) {
            return LocalDateTime.now(ZONE_SHANGHAI);
        }
        long millis = timestamp < 10_000_000_000L ? timestamp * 1000L : timestamp;
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZONE_SHANGHAI);
    }

    private BigDecimal extractNumber(Map<String, Object> properties, String key) {
        Object val = properties.get(key);
        if (val == null) {
            return null;
        }
        if (val instanceof Number num) {
            return new BigDecimal(num.toString());
        }
        try {
            return new BigDecimal(val.toString());
        } catch (NumberFormatException ex) {
            throw new BizException(ErrorCode.BAD_REQUEST, key + " 必须为合法数值");
        }
    }
}
