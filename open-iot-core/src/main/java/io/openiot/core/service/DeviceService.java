package io.openiot.core.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.openiot.common.exception.BizException;
import io.openiot.common.result.ErrorCode;
import io.openiot.core.dto.DeviceCreateReq;
import io.openiot.core.dto.DeviceVO;
import io.openiot.core.entity.IotDevice;
import io.openiot.core.entity.IotProduct;
import io.openiot.core.mapper.IotDeviceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeviceService {

    private static final String SECRET_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final IotDeviceMapper deviceMapper;
    private final ProductService productService;
    private final PasswordEncoder passwordEncoder;

    public DeviceVO create(DeviceCreateReq req) {
        IotProduct product = productService.getById(req.getProductId());

        String deviceKey = StringUtils.hasText(req.getDeviceKey())
                ? req.getDeviceKey().trim()
                : "dev_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        if (findByKey(deviceKey) != null) {
            throw new BizException(ErrorCode.CONFLICT, "deviceKey 已存在: " + deviceKey);
        }

        String rawSecret = generateSecret(24);
        long deviceNum = generateUniqueDeviceNum();

        IotDevice device = new IotDevice();
        device.setDeviceNum(deviceNum);
        device.setDeviceName(req.getDeviceName().trim());
        device.setDeviceKey(deviceKey);
        device.setDeviceSecretHash(passwordEncoder.encode(rawSecret));
        device.setProductId(product.getId());
        device.setProtocolType(StringUtils.hasText(req.getProtocolType())
                ? req.getProtocolType()
                : product.getProtocolType());
        device.setStatus(1);
        device.setOnlineStatus(0);
        deviceMapper.insert(device);

        DeviceVO vo = toVO(deviceMapper.selectById(device.getId()));
        vo.setDeviceSecret(rawSecret);
        return vo;
    }

    public Page<DeviceVO> page(int pageNum, int pageSize, Long productId, String keyword) {
        LambdaQueryWrapper<IotDevice> qw = new LambdaQueryWrapper<>();
        if (productId != null) {
            qw.eq(IotDevice::getProductId, productId);
        }
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(IotDevice::getDeviceName, keyword.trim())
                    .or()
                    .like(IotDevice::getDeviceKey, keyword.trim()));
        }
        qw.orderByDesc(IotDevice::getId);
        Page<IotDevice> entityPage = deviceMapper.selectPage(new Page<>(pageNum, pageSize), qw);

        Page<DeviceVO> voPage = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        voPage.setRecords(entityPage.getRecords().stream().map(this::toVO).toList());
        return voPage;
    }

    public DeviceVO getVOById(Long id) {
        return toVO(getEntityById(id));
    }

    public IotDevice getEntityById(Long id) {
        IotDevice device = deviceMapper.selectById(id);
        if (device == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "设备不存在");
        }
        return device;
    }

    public IotDevice findByKey(String deviceKey) {
        if (!StringUtils.hasText(deviceKey)) {
            return null;
        }
        return deviceMapper.selectOne(new LambdaQueryWrapper<IotDevice>()
                .eq(IotDevice::getDeviceKey, deviceKey.trim()));
    }

    public IotDevice findByNum(long deviceNum) {
        return deviceMapper.selectOne(new LambdaQueryWrapper<IotDevice>()
                .eq(IotDevice::getDeviceNum, deviceNum));
    }

    public DeviceVO updateStatus(Long id, int status) {
        IotDevice device = getEntityById(id);
        device.setStatus(status == 1 ? 1 : 0);
        if (device.getStatus() == 0) {
            device.setOnlineStatus(0);
        }
        deviceMapper.updateById(device);
        return toVO(deviceMapper.selectById(id));
    }

    public DeviceVO resetSecret(Long id) {
        IotDevice device = getEntityById(id);
        String rawSecret = generateSecret(24);
        device.setDeviceSecretHash(passwordEncoder.encode(rawSecret));
        deviceMapper.updateById(device);

        DeviceVO vo = toVO(deviceMapper.selectById(id));
        vo.setDeviceSecret(rawSecret);
        return vo;
    }

    public void delete(Long id) {
        getEntityById(id);
        deviceMapper.deleteById(id);
    }

    public IotDevice authenticate(String deviceKey, String rawSecret) {
        IotDevice device = findByKey(deviceKey);
        if (device == null) {
            throw new BizException(ErrorCode.DEVICE_AUTH_FAILED, "设备不存在");
        }
        if (device.getStatus() == null || device.getStatus() != 1) {
            throw new BizException(ErrorCode.DEVICE_DISABLED);
        }
        if (!StringUtils.hasText(rawSecret) || !passwordEncoder.matches(rawSecret, device.getDeviceSecretHash())) {
            throw new BizException(ErrorCode.DEVICE_AUTH_FAILED, "设备密钥错误");
        }
        return device;
    }

    public void markOnline(Long deviceId, boolean online) {
        IotDevice device = deviceMapper.selectById(deviceId);
        if (device == null) {
            return;
        }
        device.setOnlineStatus(online ? 1 : 0);
        device.setLastSeen(LocalDateTime.now());
        deviceMapper.updateById(device);
    }

    private long generateUniqueDeviceNum() {
        for (int i = 0; i < 10; i++) {
            long candidate = 100_000L + RANDOM.nextInt(900_000_000);
            if (findByNum(candidate) == null) {
                return candidate;
            }
        }
        throw new BizException(ErrorCode.INTERNAL_ERROR, "无法生成唯一设备编号");
    }

    private String generateSecret(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(SECRET_CHARS.charAt(RANDOM.nextInt(SECRET_CHARS.length())));
        }
        return sb.toString();
    }

    private DeviceVO toVO(IotDevice d) {
        DeviceVO vo = new DeviceVO();
        vo.setId(d.getId());
        vo.setDeviceNum(d.getDeviceNum());
        vo.setDeviceName(d.getDeviceName());
        vo.setDeviceKey(d.getDeviceKey());
        vo.setProductId(d.getProductId());
        vo.setProtocolType(d.getProtocolType());
        vo.setStatus(d.getStatus());
        vo.setOnlineStatus(d.getOnlineStatus());
        vo.setLastSeen(d.getLastSeen());
        vo.setCreatedAt(d.getCreatedAt());
        return vo;
    }
}
