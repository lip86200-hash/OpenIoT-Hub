package io.openiot.core.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class DeviceCreateReq {

    @NotBlank(message = "设备名称不能为空")
    private String deviceName;

    @NotNull(message = "所属产品不能为空")
    private Long productId;

    @Pattern(regexp = "^[a-zA-Z0-9_-]{3,64}$", message = "deviceKey 只能包含字母、数字、下划线或连字符，长度 3-64")
    private String deviceKey;

    @Pattern(regexp = "MQTT|TCP", message = "protocolType 必须为 MQTT 或 TCP")
    private String protocolType;
}
