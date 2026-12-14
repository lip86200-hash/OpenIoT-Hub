package io.openiot.core.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.openiot.core.entity.IotAlertRecord;
import io.openiot.core.entity.IotDevice;
import io.openiot.core.entity.IotTelemetry;
import io.openiot.core.mapper.IotAlertRecordMapper;
import io.openiot.core.mapper.IotDeviceMapper;
import io.openiot.core.mapper.IotTelemetryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final IotDeviceMapper deviceMapper;
    private final IotTelemetryMapper telemetryMapper;
    private final IotAlertRecordMapper alertRecordMapper;

    public Map<String, Object> summary() {
        long totalDevices = deviceMapper.selectCount(null);
        long onlineDevices = deviceMapper.selectCount(new LambdaQueryWrapper<IotDevice>()
                .eq(IotDevice::getOnlineStatus, 1));
        long offlineDevices = Math.max(0, totalDevices - onlineDevices);

        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        long todayTelemetry = telemetryMapper.selectCount(new LambdaQueryWrapper<IotTelemetry>()
                .ge(IotTelemetry::getTs, startOfDay));
        long openAlerts = alertRecordMapper.selectCount(new LambdaQueryWrapper<IotAlertRecord>()
                .eq(IotAlertRecord::getStatus, "OPEN"));

        List<IotAlertRecord> recentAlerts = alertRecordMapper.selectList(new LambdaQueryWrapper<IotAlertRecord>()
                .orderByDesc(IotAlertRecord::getTriggeredAt)
                .last("LIMIT 10"));
        List<IotTelemetry> latestTelemetry = telemetryMapper.selectList(new LambdaQueryWrapper<IotTelemetry>()
                .orderByDesc(IotTelemetry::getTs)
                .orderByDesc(IotTelemetry::getId)
                .last("LIMIT 20"));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalDevices", totalDevices);
        result.put("onlineDevices", onlineDevices);
        result.put("offlineDevices", offlineDevices);
        result.put("todayTelemetry", todayTelemetry);
        result.put("openAlerts", openAlerts);
        result.put("recentAlerts", recentAlerts);
        result.put("latestTelemetry", latestTelemetry);
        return result;
    }
}
