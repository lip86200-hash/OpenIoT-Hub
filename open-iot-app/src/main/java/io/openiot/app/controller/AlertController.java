package io.openiot.app.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.openiot.common.result.Result;
import io.openiot.core.dto.AlertRuleReq;
import io.openiot.core.entity.IotAlertRecord;
import io.openiot.core.entity.IotAlertRule;
import io.openiot.core.service.AlertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "告警管理")
@RestController
@RequestMapping("/api/v1/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;

    @Operation(summary = "创建告警规则")
    @PostMapping("/rules")
    public Result<IotAlertRule> createRule(@Valid @RequestBody AlertRuleReq req) {
        return Result.ok(alertService.createRule(req));
    }

    @Operation(summary = "分页查询告警规则")
    @GetMapping("/rules")
    public Result<Page<IotAlertRule>> pageRules(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.ok(alertService.pageRules(pageNum, pageSize));
    }

    @Operation(summary = "启用或禁用告警规则")
    @PatchMapping("/rules/{id}/enabled")
    public Result<IotAlertRule> toggleRule(@PathVariable Long id, @RequestParam int enabled) {
        return Result.ok(alertService.toggleRule(id, enabled));
    }

    @Operation(summary = "删除告警规则")
    @DeleteMapping("/rules/{id}")
    public Result<Void> deleteRule(@PathVariable Long id) {
        alertService.deleteRule(id);
        return Result.ok();
    }

    @Operation(summary = "分页查询告警记录")
    @GetMapping("/records")
    public Result<Page<IotAlertRecord>> pageRecords(
            @RequestParam(required = false) Long deviceId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.ok(alertService.pageRecords(deviceId, status, pageNum, pageSize));
    }

    @Operation(summary = "确认告警")
    @PostMapping("/records/{id}/ack")
    public Result<IotAlertRecord> ack(@PathVariable Long id) {
        return Result.ok(alertService.ackRecord(id));
    }

    @Operation(summary = "恢复告警")
    @PostMapping("/records/{id}/resolve")
    public Result<IotAlertRecord> resolve(@PathVariable Long id) {
        return Result.ok(alertService.resolveRecord(id));
    }
}
