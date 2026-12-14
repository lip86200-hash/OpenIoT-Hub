package io.openiot.core.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class ProductCreateReq {

    @NotBlank(message = "产品名称不能为空")
    private String productName;

    @Pattern(regexp = "^[a-zA-Z0-9_-]{3,32}$", message = "productKey 只能包含字母、数字、下划线或连字符，长度 3-32")
    private String productKey;

    @NotBlank(message = "接入协议不能为空")
    @Pattern(regexp = "MQTT|TCP", message = "protocolType 必须为 MQTT 或 TCP")
    private String protocolType = "MQTT";

    private String description = "";
}
