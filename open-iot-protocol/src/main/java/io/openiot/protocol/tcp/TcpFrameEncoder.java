package io.openiot.protocol.tcp;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;

public class TcpFrameEncoder extends MessageToByteEncoder<TcpFrame> {

    @Override
    protected void encode(ChannelHandlerContext ctx, TcpFrame frame, ByteBuf out) {
        byte[] payload = frame.getPayload() == null ? new byte[0] : frame.getPayload();
        out.writeByte(TcpFrame.HEADER_1);
        out.writeByte(TcpFrame.HEADER_2);

        int bodyStart = out.writerIndex();
        out.writeByte(frame.getVersion());
        out.writeByte(frame.getCmd());
        out.writeShort(payload.length);
        out.writeInt((int) frame.getDeviceNum());
        out.writeShort(frame.getSequence());
        if (payload.length > 0) {
            out.writeBytes(payload);
        }

        int bodyLen = out.writerIndex() - bodyStart;
        byte[] body = new byte[bodyLen];
        out.getBytes(bodyStart, body, 0, bodyLen);
        int crc = Crc16Modbus.calculate(body, 0, bodyLen);
        out.writeShortLE(crc);
    }
}
