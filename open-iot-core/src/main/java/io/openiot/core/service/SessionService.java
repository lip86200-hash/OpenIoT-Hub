package io.openiot.core.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import io.openiot.core.entity.IotDevice;
import io.openiot.core.entity.IotDeviceSession;
import io.openiot.core.event.DeviceStatusChangedEvent;
import io.openiot.core.mapper.IotDeviceSessionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final IotDeviceSessionMapper sessionMapper;
    private final DeviceService deviceService;
    private final ApplicationEventPublisher eventPublisher;

    public void onDeviceConnected(String deviceKey, String protocolType, String clientIp) {
        IotDevice device = deviceService.findByKey(deviceKey);
        if (device == null) {
            return;
        }
        deviceService.markOnline(device.getId(), true);

        IotDeviceSession session = new IotDeviceSession();
        session.setDeviceId(device.getId());
        session.setProtocolType(protocolType);
        session.setClientIp(clientIp == null ? "" : clientIp);
        session.setConnectedAt(LocalDateTime.now());
        session.setActive(1);
        sessionMapper.insert(session);

        device.setOnlineStatus(1);
        eventPublisher.publishEvent(new DeviceStatusChangedEvent(this, device, true));
    }

    public void onDeviceDisconnected(String deviceKey) {
        IotDevice device = deviceService.findByKey(deviceKey);
        if (device == null) {
            return;
        }
        deviceService.markOnline(device.getId(), false);

        sessionMapper.update(null, new LambdaUpdateWrapper<IotDeviceSession>()
                .eq(IotDeviceSession::getDeviceId, device.getId())
                .eq(IotDeviceSession::getActive, 1)
                .set(IotDeviceSession::getActive, 0)
                .set(IotDeviceSession::getDisconnectedAt, LocalDateTime.now()));

        device.setOnlineStatus(0);
        eventPublisher.publishEvent(new DeviceStatusChangedEvent(this, device, false));
    }
}
