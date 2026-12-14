package io.openiot.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.openiot.core.entity.IotDeviceProperty;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface IotDevicePropertyMapper extends BaseMapper<IotDeviceProperty> {
}
