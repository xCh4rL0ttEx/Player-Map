package info.xcharlottex.playermap.mod;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The plugin telling you where your bed is. The game itself never does. */
public record BedMessage(byte[] data) implements CustomPacketPayload {

    static final Type<BedMessage> TYPE = new Type<>(PlayerMapMod.id("bed"));

    static final StreamCodec<FriendlyByteBuf, BedMessage> CODEC =
            CustomPacketPayload.codec(BedMessage::write, BedMessage::read);

    private static BedMessage read(FriendlyByteBuf in) {
        byte[] data = new byte[in.readableBytes()];
        in.readBytes(data);
        return new BedMessage(data);
    }

    private void write(FriendlyByteBuf out) {
        out.writeBytes(data);
    }

    @Override
    public Type<BedMessage> type() {
        return TYPE;
    }
}
