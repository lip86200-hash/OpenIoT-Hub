package io.openiot.core.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("iot_alert_rule")
public class IotAlertRule {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String ruleName;
    private Long productId;
    private Long deviceId;
    private String metric;
    private String operator;
    private BigDecimal threshold;
    private String severity;
    private Integer enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
