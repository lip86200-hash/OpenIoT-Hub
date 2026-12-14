package io.openiot.core.dto;

import lombok.Data;

import java.util.Map;

@Data
public class TelemetryReportReq {
    private String deviceId;
    private Long timestamp;
    private Long sequence;
    private Map<String, Object> properties;
}
