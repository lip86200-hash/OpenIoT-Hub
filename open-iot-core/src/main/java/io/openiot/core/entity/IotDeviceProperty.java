package io.openiot.core.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("iot_device_property")
public class IotDeviceProperty {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private String identifier;
    private String name;
    private String dataType;
    private String unit;
    private LocalDateTime createdAt;
}
