package io.openiot.protocol.tcp;

public final class Crc16Modbus {

    private Crc16Modbus() {
    }

    /**
     * 计算标准 MODBUS CRC16（多项式 0xA001，初值 0xFFFF）
     */
    public static int calculate(byte[] data, int offset, int length) {
        int crc = 0xFFFF;
        for (int i = offset; i < offset + length; i++) {
            crc ^= (data[i] & 0xFF);
            for (int j = 0; j < 8; j++) {
                if ((crc & 0x0001) != 0) {
                    crc = (crc >>> 1) ^ 0xA001;
                } else {
                    crc = crc >>> 1;
                }
            }
        }
        return crc & 0xFFFF;
    }
}
