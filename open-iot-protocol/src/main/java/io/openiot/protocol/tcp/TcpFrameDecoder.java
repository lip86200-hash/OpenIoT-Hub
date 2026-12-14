package io.openiot.protocol.tcp;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * 自定义二进制协议 V1 状态机解码器：
 * [AA 55 (2B)] [Ver (1B)] [Cmd (1B)] [Len (2B BE)] [DeviceId (4B BE)] [Seq (2B BE)] [Payload (N)] [CRC16 (2B LE)]
 */
@Slf4j
public class TcpFrameDecoder extends ByteToMessageDecoder {

    private static final int HEADER_SIZE = 12;
    private static final int CRC_SIZE = 2;
    private static final int MAX_PAYLOAD_LENGTH = 8192;

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) {
        while (in.readableBytes() >= HEADER_SIZE + CRC_SIZE) {
            // 1. 帧头同步：查找 0xAA 0x55
            int syncIndex = findHeader(in);
            if (syncIndex < 0) {
                // 未找到帧头，保留最后一个可能为 0xAA 的字节
                if (in.readableBytes() > 1) {
                    in.skipBytes(in.readableBytes() - 1);
                }
                return;
            }
            if (syncIndex > in.readerIndex()) {
                in.skipBytes(syncIndex - in.readerIndex());
            }

            if (in.readableBytes() < HEADER_SIZE + CRC_SIZE) {
                return;
            }

            in.markReaderIndex();
            in.skipBytes(2); // 跳过 AA 55
            byte version = in.readByte();
            byte cmd = in.readByte();
            int payloadLen = in.readUnsignedShort();

            if (version != TcpFrame.VERSION_1 || payloadLen > MAX_PAYLOAD_LENGTH) {
                log.warn("Invalid frame header: version={}, payloadLen={}", version, payloadLen);
                // 仅跳过第一个帧头字节，继续尝试重新同步
                in.resetReaderIndex();
                in.skipBytes(1);
                continue;
            }

            int remainingNeeded = 4 + 2 + payloadLen + CRC_SIZE;
            if (in.readableBytes() < remainingNeeded) {
                // 半包，回退等待更多数据
                in.resetReaderIndex();
                return;
            }

            long deviceNum = in.readUnsignedInt();
            int sequence = in.readUnsignedShort();
            byte[] payload = new byte[payloadLen];
            if (payloadLen > 0) {
                in.readBytes(payload);
            }
            int receivedCrc = in.readUnsignedShortLE();

            // 校验 CRC16（范围：Version 至 Payload 结束，共 10 + payloadLen 字节）
            int bodyLen = 10 + payloadLen;
            byte[] crcInput = new byte[bodyLen];
            int frameStart = in.readerIndex() - bodyLen - CRC_SIZE;
            in.getBytes(frameStart, crcInput, 0, bodyLen);
            int expectedCrc = Crc16Modbus.calculate(crcInput, 0, bodyLen);

            if (receivedCrc != expectedCrc) {
                log.warn("CRC16 mismatch: expected=0x{}, actual=0x{}, deviceNum={}",
                        Integer.toHexString(expectedCrc), Integer.toHexString(receivedCrc), deviceNum);
                continue;
            }

            out.add(new TcpFrame(version, cmd, deviceNum, sequence, payload));
        }
    }

    private int findHeader(ByteBuf in) {
        int start = in.readerIndex();
        int end = in.writerIndex() - 1;
        for (int i = start; i < end; i++) {
            if (in.getByte(i) == TcpFrame.HEADER_1 && in.getByte(i + 1) == TcpFrame.HEADER_2) {
                return i;
            }
        }
        return -1;
    }
}
