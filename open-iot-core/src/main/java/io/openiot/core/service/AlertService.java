package io.openiot.core.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.openiot.common.exception.BizException;
import io.openiot.common.result.ErrorCode;
import io.openiot.core.dto.AlertRuleReq;
import io.openiot.core.entity.IotAlertRecord;
import io.openiot.core.entity.IotAlertRule;
import io.openiot.core.entity.IotDevice;
import io.openiot.core.entity.IotTelemetry;
import io.openiot.core.event.AlertTriggeredEvent;
import io.openiot.core.event.DeviceStatusChangedEvent;
import io.openiot.core.event.TelemetryIngestedEvent;
import io.openiot.core.mapper.IotAlertRecordMapper;
import io.openiot.core.mapper.IotAlertRuleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AlertService {

    private final IotAlertRuleMapper ruleMapper;
    private final IotAlertRecordMapper recordMapper;
    private final ApplicationEventPublisher eventPublisher;

    public IotAlertRule createRule(AlertRuleReq req) {
        IotAlertRule rule = new IotAlertRule();
        rule.setRuleName(req.getRuleName().trim());
        rule.setProductId(req.getProductId());
        rule.setDeviceId(req.getDeviceId());
        rule.setMetric(req.getMetric());
        rule.setOperator(req.getOperator());
        rule.setThreshold(req.getThreshold());
        rule.setSeverity(StringUtils.hasText(req.getSeverity()) ? req.getSeverity() : "WARNING");
        rule.setEnabled(req.getEnabled() == null ? 1 : req.getEnabled());
        ruleMapper.insert(rule);
        return ruleMapper.selectById(rule.getId());
    }

    public Page<IotAlertRule> pageRules(int pageNum, int pageSize) {
        return ruleMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<IotAlertRule>().orderByDesc(IotAlertRule::getId));
    }

    public IotAlertRule toggleRule(Long id, int enabled) {
        IotAlertRule rule = ruleMapper.selectById(id);
        if (rule == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "告警规则不存在");
        }
        rule.setEnabled(enabled == 1 ? 1 : 0);
        ruleMapper.updateById(rule);
        return ruleMapper.selectById(id);
    }

    public void deleteRule(Long id) {
        if (ruleMapper.deleteById(id) == 0) {
            throw new BizException(ErrorCode.NOT_FOUND, "告警规则不存在");
        }
    }

    public Page<IotAlertRecord> pageRecords(Long deviceId, String status, int pageNum, int pageSize) {
        LambdaQueryWrapper<IotAlertRecord> qw = new LambdaQueryWrapper<>();
        if (deviceId != null) {
            qw.eq(IotAlertRecord::getDeviceId, deviceId);
        }
        if (StringUtils.hasText(status)) {
            qw.eq(IotAlertRecord::getStatus, status.trim());
        }
        qw.orderByDesc(IotAlertRecord::getTriggeredAt).orderByDesc(IotAlertRecord::getId);
        return recordMapper.selectPage(new Page<>(pageNum, pageSize), qw);
    }

    public IotAlertRecord ackRecord(Long id) {
        IotAlertRecord record = recordMapper.selectById(id);
        if (record == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "告警记录不存在");
        }
        record.setStatus("ACKED");
        record.setAckedAt(LocalDateTime.now());
        recordMapper.updateById(record);
        return recordMapper.selectById(id);
    }

    public IotAlertRecord resolveRecord(Long id) {
        IotAlertRecord record = recordMapper.selectById(id);
        if (record == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "告警记录不存在");
        }
        record.setStatus("RESOLVED");
        record.setResolvedAt(LocalDateTime.now());
        recordMapper.updateById(record);
        return recordMapper.selectById(id);
    }

    @EventListener
    public void onTelemetryIngested(TelemetryIngestedEvent event) {
        IotDevice device = event.getDevice();
        IotTelemetry t = event.getTelemetry();
        List<IotAlertRule> rules = findMatchingRules(device);

        for (IotAlertRule rule : rules) {
            BigDecimal actual = switch (rule.getMetric()) {
                case "temperature" -> t.getTemperature();
                case "humidity" -> t.getHumidity();
                default -> null;
            };
            if (actual == null || rule.getThreshold() == null) {
                continue;
            }
            if (matchesThreshold(actual, rule.getOperator(), rule.getThreshold())) {
                triggerAlert(rule, device, actual.toPlainString(),
                        String.format("设备[%s] %s=%s 触发规则[%s] (%s %s)",
                                device.getDeviceName(), rule.getMetric(), actual.toPlainString(),
                                rule.getRuleName(), rule.getOperator(), rule.getThreshold()));
            }
        }
    }

    @EventListener
    public void onDeviceStatusChanged(DeviceStatusChangedEvent event) {
        if (event.isOnline()) {
            return;
        }
        IotDevice device = event.getDevice();
        List<IotAlertRule> rules = findMatchingRules(device);
        for (IotAlertRule rule : rules) {
            if ("offline".equals(rule.getMetric())) {
                triggerAlert(rule, device, "OFFLINE",
                        String.format("设备[%s] 已离线，触发规则[%s]", device.getDeviceName(), rule.getRuleName()));
            }
        }
    }

    private List<IotAlertRule> findMatchingRules(IotDevice device) {
        return ruleMapper.selectList(new LambdaQueryWrapper<IotAlertRule>()
                .eq(IotAlertRule::getEnabled, 1)
                .and(w -> w.eq(IotAlertRule::getDeviceId, device.getId())
                        .or(w2 -> w2.isNull(IotAlertRule::getDeviceId).eq(IotAlertRule::getProductId, device.getProductId()))
                        .or(w3 -> w3.isNull(IotAlertRule::getDeviceId).isNull(IotAlertRule::getProductId))));
    }

    private boolean matchesThreshold(BigDecimal actual, String operator, BigDecimal threshold) {
        int cmp = actual.compareTo(threshold);
        return switch (operator) {
            case "GT" -> cmp > 0;
            case "LT" -> cmp < 0;
            case "EQ" -> cmp == 0;
            default -> false;
        };
    }

    private void triggerAlert(IotAlertRule rule, IotDevice device, String triggerValue, String message) {
        IotAlertRecord record = new IotAlertRecord();
        record.setRuleId(rule.getId());
        record.setDeviceId(device.getId());
        record.setMetric(rule.getMetric());
        record.setTriggerValue(triggerValue);
        record.setMessage(message);
        record.setSeverity(rule.getSeverity());
        record.setStatus("OPEN");
        record.setTriggeredAt(LocalDateTime.now());
        recordMapper.insert(record);

        eventPublisher.publishEvent(new AlertTriggeredEvent(this, device, record));
    }
}
