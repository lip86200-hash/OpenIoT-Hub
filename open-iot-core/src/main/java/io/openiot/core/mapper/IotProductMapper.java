package io.openiot.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.openiot.core.entity.IotProduct;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface IotProductMapper extends BaseMapper<IotProduct> {
}
