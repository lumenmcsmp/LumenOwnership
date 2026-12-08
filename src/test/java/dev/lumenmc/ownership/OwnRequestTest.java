package dev.lumenmc.ownership;

import static org.junit.jupiter.api.Assertions.*;

import dev.lumenmc.ownership.net.OwnRequest;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

class OwnRequestTest {
    @Test
    void roundTrips() {
        for (int action : new int[]{OwnRequest.MARK, OwnRequest.CLEAR}) {
            for (int slot : new int[]{0, 8, 36, 40}) {
                ByteBuf buf = Unpooled.buffer();
                OwnRequest.CODEC.encode(buf, new OwnRequest(action, slot));
                assertEquals(new OwnRequest(action, slot), OwnRequest.CODEC.decode(buf));
                assertEquals(0, buf.readableBytes());
            }
        }
    }

    @Test
    void channelIsVersioned() {
        assertEquals("lumenownership:own_v2", OwnRequest.TYPE.id().toString());
    }
}
