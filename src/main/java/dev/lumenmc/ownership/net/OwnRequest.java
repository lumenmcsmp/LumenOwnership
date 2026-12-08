package dev.lumenmc.ownership.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * C2S: mark ({@link #MARK}) or unmark ({@link #CLEAR}) the item in inventory index {@code slot}
 * (0-35 main, 36-39 armor, 40 offhand). The server decides everything; the client only asks.
 */
public record OwnRequest(int action, int slot) implements CustomPacketPayload {
    public static final int MARK = 0;
    public static final int CLEAR = 1;
    public static final Type<OwnRequest> TYPE = new Type<>(Identifier.fromNamespaceAndPath("lumenownership", "own_v2"));
    public static final StreamCodec<ByteBuf, OwnRequest> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OwnRequest::action,
            ByteBufCodecs.VAR_INT, OwnRequest::slot,
            OwnRequest::new);

    @Override
    public Type<OwnRequest> type() {
        return TYPE;
    }
}
