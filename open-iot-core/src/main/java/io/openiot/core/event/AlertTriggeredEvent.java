package io.openiot.core.event;

import io.openiot.core.entity.IotAlertRecord;
import io.openiot.core.entity.IotDevice;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class AlertTriggeredEvent extends ApplicationEvent {

    private final IotDevice device;
    private final IotAlertRecord alertRecord;

    public AlertTriggeredEvent(Object source, IotDevice device, IotAlertRecord alertRecord) {
        super(source);
        this.device = device;
        this.alertRecord = alertRecord;
    }
}
