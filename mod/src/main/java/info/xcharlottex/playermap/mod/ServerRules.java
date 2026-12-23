package info.xcharlottex.playermap.mod;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** What the server lets you see. Everything is allowed until it says otherwise. */
public record ServerRules(boolean map, boolean players, boolean mobs, boolean caves) implements CustomPacketPayload {

    static final ServerRules ALL = new ServerRules(true, true, true, true);

    static final Type<ServerRules> TYPE = new Type<>(PlayerMapMod.id("rules"));

    // one byte, a bit for each thing that's allowed
    static final StreamCodec<FriendlyByteBuf, ServerRules> CODEC =
            CustomPacketPayload.codec(ServerRules::write, ServerRules::read);

    private static ServerRules read(FriendlyByteBuf in) {
        int bits = in.readByte();
        // newer plugins might send more
        in.skipBytes(in.readableBytes());
        return new ServerRules((bits & 1) != 0, (bits & 2) != 0, (bits & 4) != 0, (bits & 8) != 0);
    }

    private void write(FriendlyByteBuf out) {
        out.writeByte((map ? 1 : 0) | (players ? 2 : 0) | (mobs ? 4 : 0) | (caves ? 8 : 0));
    }

    @Override
    public Type<ServerRules> type() {
        return TYPE;
    }
}
