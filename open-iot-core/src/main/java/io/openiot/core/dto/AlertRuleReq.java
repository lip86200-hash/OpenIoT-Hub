package io.openiot.core.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AlertRuleReq {

    @NotBlank(message = "规则名称不能为空")
    private String ruleName;

    private Long productId;
    private Long deviceId;

    @NotBlank(message = "监控指标不能为空")
    @Pattern(regexp = "temperature|humidity|offline", message = "metric 必须为 temperature, humidity 或 offline")
    private String metric;

    @NotBlank(message = "比较符不能为空")
    @Pattern(regexp = "GT|LT|EQ", message = "operator 必须为 GT, LT 或 EQ")
    private String operator;

    private BigDecimal threshold;

    @Pattern(regexp = "INFO|WARNING|CRITICAL", message = "severity 必须为 INFO, WARNING 或 CRITICAL")
    private String severity = "WARNING";

    private Integer enabled = 1;
}
