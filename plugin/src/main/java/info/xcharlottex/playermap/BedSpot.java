package info.xcharlottex.playermap;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/** Where a bed is, the way the mod reads it. */
final class BedSpot {

    /** An empty message means no bed. */
    static final byte[] NONE = new byte[0];

    private BedSpot() {
    }

    /** Three numbers, then the dimension. */
    static byte[] message(String dimension, int x, int y, int z) {
        byte[] name = dimension.getBytes(StandardCharsets.UTF_8);
        return ByteBuffer.allocate(12 + name.length).putInt(x).putInt(y).putInt(z).put(name).array();
    }
}
