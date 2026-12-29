package info.xcharlottex.playermap.mod;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The plugin telling you where your homes are. */
public record HomesMessage(byte[] data) implements CustomPacketPayload {

    static final Type<HomesMessage> TYPE = new Type<>(PlayerMapMod.id("homes"));

    static final StreamCodec<FriendlyByteBuf, HomesMessage> CODEC =
            CustomPacketPayload.codec(HomesMessage::write, HomesMessage::read);

    private static HomesMessage read(FriendlyByteBuf in) {
        byte[] data = new byte[in.readableBytes()];
        in.readBytes(data);
        return new HomesMessage(data);
    }

    private void write(FriendlyByteBuf out) {
        out.writeBytes(data);
    }

    @Override
    public Type<HomesMessage> type() {
        return TYPE;
    }
}
