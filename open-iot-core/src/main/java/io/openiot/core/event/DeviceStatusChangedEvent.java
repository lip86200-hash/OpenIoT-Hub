package io.openiot.core.event;

import io.openiot.core.entity.IotDevice;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class DeviceStatusChangedEvent extends ApplicationEvent {

    private final IotDevice device;
    private final boolean online;

    public DeviceStatusChangedEvent(Object source, IotDevice device, boolean online) {
        super(source);
        this.device = device;
        this.online = online;
    }
}
