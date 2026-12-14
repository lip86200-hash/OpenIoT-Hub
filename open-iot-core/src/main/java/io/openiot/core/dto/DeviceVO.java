package io.openiot.core.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class DeviceVO {
    private Long id;
    private Long deviceNum;
    private String deviceName;
    private String deviceKey;
    private Long productId;
    private String protocolType;
    private Integer status;
    private Integer onlineStatus;
    private LocalDateTime lastSeen;
    private LocalDateTime createdAt;
    /** 仅在创建或重置密钥时返回明文一次，其余查询均为 null */
    private String deviceSecret;
}
