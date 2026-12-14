package io.openiot.app.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.openiot.common.result.Result;
import io.openiot.core.dto.DeviceCreateReq;
import io.openiot.core.dto.DeviceVO;
import io.openiot.core.entity.IotDevice;
import io.openiot.core.service.DeviceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "设备管理")
@RestController
@RequestMapping("/api/v1/devices")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;

    @Operation(summary = "注册设备（仅创建时返回一次明文密钥）")
    @PostMapping
    public Result<DeviceVO> create(@Valid @RequestBody DeviceCreateReq req) {
        return Result.ok(deviceService.create(req));
    }

    @Operation(summary = "分页查询设备")
    @GetMapping
    public Result<Page<DeviceVO>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String keyword) {
        return Result.ok(deviceService.page(pageNum, pageSize, productId, keyword));
    }

    @Operation(summary = "获取设备详情")
    @GetMapping("/{id}")
    public Result<DeviceVO> getById(@PathVariable Long id) {
        return Result.ok(deviceService.getVOById(id));
    }

    @Operation(summary = "启用或禁用设备")
    @PatchMapping("/{id}/status")
    public Result<DeviceVO> updateStatus(@PathVariable Long id, @RequestParam int status) {
        return Result.ok(deviceService.updateStatus(id, status));
    }

    @Operation(summary = "重置设备密钥")
    @PostMapping("/{id}/reset-secret")
    public Result<DeviceVO> resetSecret(@PathVariable Long id) {
        return Result.ok(deviceService.resetSecret(id));
    }

    @Operation(summary = "删除设备")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        deviceService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "设备凭据认证校验")
    @PostMapping("/authenticate")
    public Result<Map<String, Object>> authenticate(@Valid @RequestBody DeviceAuthReq req) {
        IotDevice device = deviceService.authenticate(req.getDeviceKey(), req.getDeviceSecret());
        return Result.ok(Map.of(
                "deviceId", device.getId(),
                "deviceNum", device.getDeviceNum(),
                "deviceKey", device.getDeviceKey(),
                "productId", device.getProductId()
        ));
    }

    @Data
    public static class DeviceAuthReq {
        @NotBlank(message = "deviceKey 不能为空")
        private String deviceKey;
        @NotBlank(message = "deviceSecret 不能为空")
        private String deviceSecret;
    }
}
