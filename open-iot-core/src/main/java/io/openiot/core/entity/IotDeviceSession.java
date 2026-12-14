package io.openiot.core.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("iot_device_session")
public class IotDeviceSession {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deviceId;
    private String protocolType;
    private String clientIp;
    private LocalDateTime connectedAt;
    private LocalDateTime disconnectedAt;
    private Integer active;
}
