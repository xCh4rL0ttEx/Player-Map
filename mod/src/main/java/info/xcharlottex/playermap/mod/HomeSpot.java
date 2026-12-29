package info.xcharlottex.playermap.mod;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** One of your homes. No Minecraft code in here, so it can be tested. */
record HomeSpot(String name, String dimension, int x, int y, int z) {

    /** What the plugin sends: how many, then each one. A broken message means none. */
    static List<HomeSpot> read(byte[] message) {
        List<HomeSpot> homes = new ArrayList<>();
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(message))) {
            int count = in.readUnsignedShort();
            for (int i = 0; i < count; i++) {
                homes.add(new HomeSpot(in.readUTF(), in.readUTF(), in.readInt(), in.readInt(), in.readInt()));
            }
        } catch (IOException e) {
            return List.of();
        }
        return homes;
    }
}
