package io.openiot.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.openiot.core.entity.IotTelemetry;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface IotTelemetryMapper extends BaseMapper<IotTelemetry> {
}
