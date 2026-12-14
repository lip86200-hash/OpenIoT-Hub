package io.openiot.protocol.tcp;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class TcpProtocolTest {

    @Test
    void codec_shouldHandleNormalHalfStickyGarbageAndBadCrc() {
        EmbeddedChannel channel = new EmbeddedChannel(new TcpFrameDecoder(), new TcpFrameEncoder());

        byte[] payload1 = "{\"temperature\":25.5}".getBytes(StandardCharsets.UTF_8);
        byte[] payload2 = "{\"humidity\":60.0}".getBytes(StandardCharsets.UTF_8);

        TcpFrame f1 = new TcpFrame(TcpFrame.VERSION_1, TcpFrame.CMD_TELEMETRY, 100001L, 1, payload1);
        TcpFrame f2 = new TcpFrame(TcpFrame.VERSION_1, TcpFrame.CMD_HEARTBEAT, 100001L, 2, payload2);

        assertThat(channel.writeOutbound(f1, f2)).isTrue();
        ByteBuf buf1 = channel.readOutbound();
        ByteBuf buf2 = channel.readOutbound();

        // 1. 垃圾前缀 + 半包 + 粘包测试
        ByteBuf combined = Unpooled.buffer();
        combined.writeBytes(new byte[]{0x00, (byte) 0xFF, 0x12}); // 垃圾前缀
        combined.writeBytes(buf1);
        combined.writeBytes(buf2);

        // 拆成 5 字节一份喂入，验证半包重组 + 粘包拆包
        while (combined.readableBytes() > 0) {
            int chunk = Math.min(5, combined.readableBytes());
            channel.writeInbound(combined.readRetainedSlice(chunk));
        }

        TcpFrame decoded1 = channel.readInbound();
        TcpFrame decoded2 = channel.readInbound();
        assertThat(decoded1).isNotNull();
        assertThat(decoded1.getCmd()).isEqualTo(TcpFrame.CMD_TELEMETRY);
        assertThat(decoded1.getDeviceNum()).isEqualTo(100001L);
        assertThat(new String(decoded1.getPayload(), StandardCharsets.UTF_8)).isEqualTo("{\"temperature\":25.5}");

        assertThat(decoded2).isNotNull();
        assertThat(decoded2.getCmd()).isEqualTo(TcpFrame.CMD_HEARTBEAT);
        assertThat(decoded2.getSequence()).isEqualTo(2);

        // 2. CRC16 错误帧应被丢弃
        channel.writeOutbound(new TcpFrame(TcpFrame.VERSION_1, TcpFrame.CMD_HEARTBEAT, 100001L, 3, new byte[0]));
        ByteBuf badCrcBuf = channel.readOutbound();
        int lastIdx = badCrcBuf.writerIndex() - 1;
        badCrcBuf.setByte(lastIdx, badCrcBuf.getByte(lastIdx) ^ 0xFF);
        channel.writeInbound(badCrcBuf);
        assertThat((Object) channel.readInbound()).isNull();

        buf1.release();
        buf2.release();
        combined.release();
        channel.finish();
    }
}
