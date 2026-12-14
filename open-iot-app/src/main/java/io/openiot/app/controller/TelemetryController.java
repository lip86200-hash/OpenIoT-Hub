package io.openiot.app.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.openiot.common.result.Result;
import io.openiot.core.entity.IotTelemetry;
import io.openiot.core.service.TelemetryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

@Tag(name = "遥测数据")
@RestController
@RequestMapping("/api/v1/telemetry")
@RequiredArgsConstructor
public class TelemetryController {

    private final TelemetryService telemetryService;

    @Operation(summary = "分页查询历史数据")
    @GetMapping("/history")
    public Result<Page<IotTelemetry>> history(
            @RequestParam(required = false) Long deviceId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.ok(telemetryService.queryHistory(deviceId, start, end, pageNum, pageSize));
    }

    @Operation(summary = "查询最新遥测数据")
    @GetMapping("/latest")
    public Result<List<IotTelemetry>> latest(
            @RequestParam(required = false) Long deviceId,
            @RequestParam(defaultValue = "20") int limit) {
        return Result.ok(telemetryService.latest(deviceId, limit));
    }

    @Operation(summary = "导出 CSV 历史数据")
    @GetMapping("/export")
    public void exportCsv(
            @RequestParam(required = false) Long deviceId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,
            HttpServletResponse response) throws IOException {
        response.setContentType("text/csv; charset=UTF-8");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("Content-Disposition", "attachment; filename=\"telemetry_export.csv\"");

        Page<IotTelemetry> page = telemetryService.queryHistory(deviceId, start, end, 1, 5000);
        try (PrintWriter writer = response.getWriter()) {
            writer.write('\uFEFF');
            writer.println("id,device_id,sequence,timestamp,temperature,humidity,properties_json");
            for (IotTelemetry t : page.getRecords()) {
                String jsonEscaped = "\"" + (t.getPropertiesJson() == null ? "" : t.getPropertiesJson().replace("\"", "\"\"")) + "\"";
                writer.printf("%d,%d,%d,%s,%s,%s,%s%n",
                        t.getId(),
                        t.getDeviceId(),
                        t.getSequence(),
                        t.getTs(),
                        t.getTemperature() == null ? "" : t.getTemperature().toPlainString(),
                        t.getHumidity() == null ? "" : t.getHumidity().toPlainString(),
                        jsonEscaped);
            }
        }
    }
}
