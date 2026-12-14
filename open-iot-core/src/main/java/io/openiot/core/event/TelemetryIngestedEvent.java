package io.openiot.core.event;

import io.openiot.core.entity.IotDevice;
import io.openiot.core.entity.IotTelemetry;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class TelemetryIngestedEvent extends ApplicationEvent {

    private final IotDevice device;
    private final IotTelemetry telemetry;

    public TelemetryIngestedEvent(Object source, IotDevice device, IotTelemetry telemetry) {
        super(source);
        this.device = device;
        this.telemetry = telemetry;
    }
}
