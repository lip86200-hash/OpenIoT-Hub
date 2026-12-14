package io.openiot.protocol.tcp;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TcpFrame {

    public static final byte HEADER_1 = (byte) 0xAA;
    public static final byte HEADER_2 = (byte) 0x55;
    public static final byte VERSION_1 = 0x01;

    public static final byte CMD_AUTH = 0x01;
    public static final byte CMD_HEARTBEAT = 0x02;
    public static final byte CMD_TELEMETRY = 0x03;
    public static final byte CMD_COMMAND = 0x04;

    private byte version;
    private byte cmd;
    private long deviceNum;
    private int sequence;
    private byte[] payload;

    public static TcpFrame ack(byte reqCmd, long deviceNum, int sequence, byte[] payload) {
        return new TcpFrame(VERSION_1, (byte) (reqCmd | 0x80), deviceNum, sequence, payload);
    }
}
