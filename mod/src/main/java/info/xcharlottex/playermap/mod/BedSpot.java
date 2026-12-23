package info.xcharlottex.playermap.mod;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/** Where your bed is. No Minecraft code in here, so it can be tested. */
record BedSpot(String dimension, int x, int y, int z) {

    /** What the plugin sends: three numbers, then the dimension. Nothing at all means no bed. */
    static BedSpot read(byte[] message) {
        if (message.length <= 12) return null;
        ByteBuffer in = ByteBuffer.wrap(message);
        int x = in.getInt();
        int y = in.getInt();
        int z = in.getInt();
        return new BedSpot(new String(message, 12, message.length - 12, StandardCharsets.UTF_8), x, y, z);
    }

    /** How it's kept in the config, like "minecraft:overworld 10 64 -20". */
    String text() {
        return dimension + " " + x + " " + y + " " + z;
    }

    static BedSpot parse(String text) {
        if (text == null) return null;
        String[] parts = text.trim().split(" ");
        if (parts.length != 4) return null;
        try {
            return new BedSpot(parts[0], Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
