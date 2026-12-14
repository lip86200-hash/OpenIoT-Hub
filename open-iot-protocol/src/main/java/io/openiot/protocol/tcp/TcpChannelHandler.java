package io.openiot.protocol.tcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.timeout.IdleStateEvent;
import io.netty.util.AttributeKey;
import io.openiot.core.dto.TelemetryReportReq;
import io.openiot.core.entity.IotDevice;
import io.openiot.core.service.DeviceService;
import io.openiot.core.service.SessionService;
import io.openiot.core.service.TelemetryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@ChannelHandler.Sharable
@RequiredArgsConstructor
public class TcpChannelHandler extends SimpleChannelInboundHandler<TcpFrame> {

    private static final AttributeKey<String> ATTR_DEVICE_KEY = AttributeKey.valueOf("deviceKey");
    private static final AttributeKey<Long> ATTR_DEVICE_NUM = AttributeKey.valueOf("deviceNum");

    private final DeviceService deviceService;
    private final TelemetryService telemetryService;
    private final SessionService sessionService;
    private final ObjectMapper objectMapper;

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, TcpFrame frame) {
        byte cmd = frame.getCmd();
        if (cmd == TcpFrame.CMD_AUTH) {
            handleAuth(ctx, frame);
            return;
        }

        String deviceKey = ctx.channel().attr(ATTR_DEVICE_KEY).get();
        Long boundNum = ctx.channel().attr(ATTR_DEVICE_NUM).get();
        if (deviceKey == null || boundNum == null || boundNum != frame.getDeviceNum()) {
            sendAck(ctx, frame, 401, "unauthorized");
            ctx.close();
            return;
        }

        if (cmd == TcpFrame.CMD_HEARTBEAT) {
            IotDevice device = deviceService.findByKey(deviceKey);
            if (device != null && device.getStatus() == 1) {
                deviceService.markOnline(device.getId(), true);
                sendAck(ctx, frame, 0, "ok");
            } else {
                sendAck(ctx, frame, 403, "disabled");
                ctx.close();
            }
        } else if (cmd == TcpFrame.CMD_TELEMETRY) {
            handleTelemetry(ctx, frame, deviceKey);
        } else {
            sendAck(ctx, frame, 400, "unsupported cmd");
        }
    }

    private void handleAuth(ChannelHandlerContext ctx, TcpFrame frame) {
        try {
            String json = new String(frame.getPayload(), StandardCharsets.UTF_8);
            JsonNode node = objectMapper.readTree(json);
            String deviceKey = node.path("deviceKey").asText("");
            String deviceSecret = node.path("deviceSecret").asText("");

            IotDevice device = deviceService.authenticate(deviceKey, deviceSecret);
            if (device.getDeviceNum() == null || device.getDeviceNum() != frame.getDeviceNum()) {
                sendAck(ctx, frame, 401, "deviceNum mismatch");
                ctx.close();
                return;
            }

            ctx.channel().attr(ATTR_DEVICE_KEY).set(device.getDeviceKey());
            ctx.channel().attr(ATTR_DEVICE_NUM).set(device.getDeviceNum());

            String clientIp = ctx.channel().remoteAddress() instanceof InetSocketAddress addr
                    ? addr.getAddress().getHostAddress() : "";
            sessionService.onDeviceConnected(device.getDeviceKey(), "TCP", clientIp);

            sendAck(ctx, frame, 0, "ok");
            log.info("TCP device authenticated: deviceKey={}, deviceNum={}", device.getDeviceKey(), device.getDeviceNum());
        } catch (Exception ex) {
            log.warn("TCP auth failed: {}", ex.getMessage());
            sendAck(ctx, frame, 401, "auth failed");
            ctx.close();
        }
    }

    private void handleTelemetry(ChannelHandlerContext ctx, TcpFrame frame, String deviceKey) {
        try {
            String json = new String(frame.getPayload(), StandardCharsets.UTF_8);
            TelemetryReportReq req = objectMapper.readValue(json, TelemetryReportReq.class);
            if (req.getSequence() == null) {
                req.setSequence((long) frame.getSequence());
            }
            telemetryService.ingestByDeviceKey(deviceKey, req);
            sendAck(ctx, frame, 0, "ok");
        } catch (Exception ex) {
            log.warn("TCP telemetry error for deviceKey={}: {}", deviceKey, ex.getMessage());
            sendAck(ctx, frame, 400, ex.getMessage());
        }
    }

    private void sendAck(ChannelHandlerContext ctx, TcpFrame req, int code, String msg) {
        byte[] body = ("{\"code\":" + code + ",\"msg\":\"" + msg.replace("\"", "") + "\"}")
                .getBytes(StandardCharsets.UTF_8);
        ctx.writeAndFlush(TcpFrame.ack(req.getCmd(), req.getDeviceNum(), req.getSequence(), body));
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent) {
            log.info("TCP idle timeout, closing channel");
            ctx.close();
        } else {
            super.userEventTriggered(ctx, evt);
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        String deviceKey = ctx.channel().attr(ATTR_DEVICE_KEY).get();
        if (deviceKey != null) {
            sessionService.onDeviceDisconnected(deviceKey);
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.warn("TCP channel error: {}", cause.getMessage());
        ctx.close();
    }
}
