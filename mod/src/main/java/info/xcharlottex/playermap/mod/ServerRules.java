package info.xcharlottex.playermap.mod;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** What the server lets you see. Everything is allowed until it says otherwise. */
public record ServerRules(boolean map, boolean players, boolean mobs, boolean caves,
                          boolean compass, boolean clock, boolean homes, boolean waypoints) implements CustomPacketPayload {

    static final ServerRules ALL = new ServerRules(true, true, true, true, true, true, true, true);

    static final Type<ServerRules> TYPE = new Type<>(PlayerMapMod.id("rules"));

    // a bit for each thing that's allowed, newer things are in the bytes after
    static final StreamCodec<FriendlyByteBuf, ServerRules> CODEC =
            CustomPacketPayload.codec(ServerRules::write, ServerRules::read);

    private static ServerRules read(FriendlyByteBuf in) {
        int bits = in.readByte();
        // plugins from before 0.8.0 don't send the second one
        int more = in.isReadable() ? in.readByte() : 3;
        // or the third one before 0.9.0
        int marks = in.isReadable() ? in.readByte() : 3;
        // newer plugins might send more
        in.skipBytes(in.readableBytes());
        return new ServerRules((bits & 1) != 0, (bits & 2) != 0, (bits & 4) != 0, (bits & 8) != 0,
                (more & 1) != 0, (more & 2) != 0, (marks & 1) != 0, (marks & 2) != 0);
    }

    private void write(FriendlyByteBuf out) {
        out.writeByte((map ? 1 : 0) | (players ? 2 : 0) | (mobs ? 4 : 0) | (caves ? 8 : 0));
        out.writeByte((compass ? 1 : 0) | (clock ? 2 : 0));
        out.writeByte((homes ? 1 : 0) | (waypoints ? 2 : 0));
    }

    @Override
    public Type<ServerRules> type() {
        return TYPE;
    }
}
