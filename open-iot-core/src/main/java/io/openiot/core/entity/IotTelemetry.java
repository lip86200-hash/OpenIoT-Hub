package io.openiot.core.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("iot_telemetry")
public class IotTelemetry {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deviceId;
    private Long sequence;
    private LocalDateTime ts;
    private BigDecimal temperature;
    private BigDecimal humidity;
    private String propertiesJson;
    private LocalDateTime createdAt;
}
