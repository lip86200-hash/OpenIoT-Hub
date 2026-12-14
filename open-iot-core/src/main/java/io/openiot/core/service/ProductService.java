package io.openiot.core.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.openiot.common.exception.BizException;
import io.openiot.common.result.ErrorCode;
import io.openiot.core.dto.ProductCreateReq;
import io.openiot.core.entity.IotDevice;
import io.openiot.core.entity.IotProduct;
import io.openiot.core.mapper.IotDeviceMapper;
import io.openiot.core.mapper.IotProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final IotProductMapper productMapper;
    private final IotDeviceMapper deviceMapper;

    public IotProduct create(ProductCreateReq req) {
        String key = StringUtils.hasText(req.getProductKey())
                ? req.getProductKey().trim()
                : "prod_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);

        Long exists = productMapper.selectCount(new LambdaQueryWrapper<IotProduct>()
                .eq(IotProduct::getProductKey, key));
        if (exists > 0) {
            throw new BizException(ErrorCode.CONFLICT, "productKey 已存在: " + key);
        }

        IotProduct product = new IotProduct();
        product.setProductKey(key);
        product.setProductName(req.getProductName().trim());
        product.setProtocolType(req.getProtocolType());
        product.setDescription(req.getDescription() == null ? "" : req.getDescription());
        productMapper.insert(product);
        return productMapper.selectById(product.getId());
    }

    public Page<IotProduct> page(int pageNum, int pageSize, String keyword) {
        LambdaQueryWrapper<IotProduct> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            qw.like(IotProduct::getProductName, keyword.trim())
              .or()
              .like(IotProduct::getProductKey, keyword.trim());
        }
        qw.orderByDesc(IotProduct::getId);
        return productMapper.selectPage(new Page<>(pageNum, pageSize), qw);
    }

    public IotProduct getById(Long id) {
        IotProduct product = productMapper.selectById(id);
        if (product == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "产品不存在");
        }
        return product;
    }

    public IotProduct update(Long id, ProductCreateReq req) {
        IotProduct existing = getById(id);
        existing.setProductName(req.getProductName().trim());
        existing.setProtocolType(req.getProtocolType());
        existing.setDescription(req.getDescription() == null ? "" : req.getDescription());
        productMapper.updateById(existing);
        return productMapper.selectById(id);
    }

    public void delete(Long id) {
        getById(id);
        Long deviceCount = deviceMapper.selectCount(new LambdaQueryWrapper<IotDevice>()
                .eq(IotDevice::getProductId, id));
        if (deviceCount > 0) {
            throw new BizException(ErrorCode.CONFLICT, "该产品下仍有设备，请先删除设备");
        }
        productMapper.deleteById(id);
    }
}
