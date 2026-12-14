package io.openiot.core.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("iot_product")
public class IotProduct {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String productKey;
    private String productName;
    private String protocolType;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
