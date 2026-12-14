package io.openiot.core.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("iot_device")
public class IotDevice {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deviceNum;
    private String deviceName;
    private String deviceKey;
    private String deviceSecretHash;
    private Long productId;
    private String protocolType;
    private Integer status;
    private Integer onlineStatus;
    private LocalDateTime lastSeen;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
