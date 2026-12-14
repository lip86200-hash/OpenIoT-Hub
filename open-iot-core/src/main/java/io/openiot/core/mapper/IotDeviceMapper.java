package io.openiot.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.openiot.core.entity.IotDevice;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface IotDeviceMapper extends BaseMapper<IotDevice> {
}
