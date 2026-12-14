package io.openiot.core.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("iot_alert_record")
public class IotAlertRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long ruleId;
    private Long deviceId;
    private String metric;
    private String triggerValue;
    private String message;
    private String severity;
    private String status;
    private LocalDateTime triggeredAt;
    private LocalDateTime ackedAt;
    private LocalDateTime resolvedAt;
}
