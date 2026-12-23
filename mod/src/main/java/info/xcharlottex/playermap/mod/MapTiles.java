package info.xcharlottex.playermap.mod;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** Remembers the colours of chunks, and lays them out as one square picture around you. */
public final class MapTiles {

    /** Picture size in blocks. */
    static final int SIZE = 256;
    /** How far you can walk, in blocks, before the picture is laid out again. */
    private static final int DRIFT = 16;
    /** Chunks further than this are forgotten. */
    private static final int KEEP = 24;

    private final Map<Long, int[]> tiles = new HashMap<>();
    final int[] pixels = new int[SIZE * SIZE];

    // block position of the top left pixel
    int originX;
    int originZ;
    private boolean placed;
    private boolean changed;

    private static long key(int chunkX, int chunkZ) {
        return (long) chunkX << 32 | chunkZ & 0xFFFFFFFFL;
    }

    void put(int chunkX, int chunkZ, int[] colours) {
        int[] old = tiles.put(key(chunkX, chunkZ), colours);
        if (placed && !Arrays.equals(old, colours)) paint(chunkX, chunkZ, colours);
    }

    /** Keeps the picture around this block. */
    void centre(int blockX, int blockZ) {
        if (placed && Math.abs(blockX - originX - SIZE / 2) <= DRIFT
                && Math.abs(blockZ - originZ - SIZE / 2) <= DRIFT) return;
        originX = (blockX >> 4 << 4) - SIZE / 2;
        originZ = (blockZ >> 4 << 4) - SIZE / 2;
        placed = true;
        changed = true;
        Arrays.fill(pixels, 0);
        int cx = blockX >> 4;
        int cz = blockZ >> 4;
        tiles.entrySet().removeIf(e -> {
            int x = (int) (e.getKey() >> 32);
            int z = e.getKey().intValue();
            return Math.abs(x - cx) > KEEP || Math.abs(z - cz) > KEEP;
        });
        tiles.forEach((k, colours) -> paint((int) (k >> 32), k.intValue(), colours));
    }

    private void paint(int chunkX, int chunkZ, int[] colours) {
        int left = (chunkX << 4) - originX;
        int top = (chunkZ << 4) - originZ;
        // the origin is always on a chunk edge, so a chunk is fully in or fully out
        if (left < 0 || top < 0 || left >= SIZE || top >= SIZE) return;
        for (int z = 0; z < 16; z++) {
            System.arraycopy(colours, z * 16, pixels, (top + z) * SIZE + left, 16);
        }
        changed = true;
    }

    void clear() {
        tiles.clear();
        Arrays.fill(pixels, 0);
        placed = false;
        changed = true;
    }

    /** True once after the picture changes. */
    boolean takeChanged() {
        boolean was = changed;
        changed = false;
        return was;
    }
}
