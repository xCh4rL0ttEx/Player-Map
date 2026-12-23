package info.xcharlottex.playermap.mod;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

/** Reads the colours of the ground, a few chunks at a time so it doesn't slow the game down. */
public final class MapScanner {

    private static final int CHUNKS_PER_TICK = 6;
    private static final int[][] ORDER = MapMath.spiral(8);
    /** How far down to look for a cave floor. */
    private static final int CAVE_DEPTH = 24;

    final MapTiles surface = new MapTiles();
    final MapTiles cave = new MapTiles();
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private int next;
    private int tick;
    boolean underground;

    void clear() {
        surface.clear();
        cave.clear();
        next = 0;
        underground = false;
    }

    MapTiles shown() {
        return underground ? cave : surface;
    }

    void tick(ClientLevel level, LocalPlayer player, boolean cavesAllowed) {
        int x = player.getBlockX();
        int z = player.getBlockZ();
        if (tick++ % 10 == 0) {
            boolean now = cavesAllowed && isUnderground(level, player);
            if (now != underground) {
                underground = now;
                // old cave floors are from another height
                if (now) cave.clear();
                next = 0;
            }
        }
        shown().centre(x, z);
        for (int i = 0; i < CHUNKS_PER_TICK; i++) {
            int[] offset = ORDER[next];
            next = (next + 1) % ORDER.length;
            int cx = (x >> 4) + offset[0];
            int cz = (z >> 4) + offset[1];
            LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
            if (chunk == null) continue;
            int[] colours = underground ? caveTile(level, chunk, cx, cz, player.getBlockY()) : surfaceTile(level, chunk, cx, cz);
            shown().put(cx, cz, colours);
        }
    }

    // a roof over your head isn't enough, or every house would count
    private boolean isUnderground(ClientLevel level, LocalPlayer player) {
        if (level.dimensionType().hasCeiling()) return true;
        BlockPos at = player.blockPosition();
        if (level.canSeeSky(at.above())) return false;
        return level.getHeight(Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ()) - at.getY() > 8;
    }

    private int[] surfaceTile(ClientLevel level, LevelChunk chunk, int cx, int cz) {
        int[] out = new int[256];
        int min = level.getMinY();
        for (int x = 0; x < 16; x++) {
            int north = Integer.MIN_VALUE;
            for (int z = 0; z < 16; z++) {
                int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + 1;
                pos.set((cx << 4) + x, y, (cz << 4) + z);
                BlockState state = chunk.getBlockState(pos);
                MapColor colour = state.getMapColor(level, pos);
                while (colour == MapColor.NONE && y > min) {
                    pos.setY(--y);
                    state = chunk.getBlockState(pos);
                    colour = state.getMapColor(level, pos);
                }
                if (colour == MapColor.NONE) {
                    north = y;
                    continue;
                }
                if (colour == MapColor.WATER) {
                    int depth = 0;
                    while (depth < 12 && !chunk.getFluidState(pos).isEmpty()) {
                        depth++;
                        pos.setY(y - depth);
                    }
                    out[z * 16 + x] = MapMath.water(colour.col, depth);
                } else {
                    out[z * 16 + x] = MapMath.shade(colour.col, y, north == Integer.MIN_VALUE ? y : north);
                }
                north = y;
            }
        }
        return out;
    }

    // the floor under the first gap at or below your head, black where it's solid
    private int[] caveTile(ClientLevel level, LevelChunk chunk, int cx, int cz, int feet) {
        int[] out = new int[256];
        int min = Math.max(level.getMinY(), feet - CAVE_DEPTH);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int colour = 0xFF000000;
                boolean gap = false;
                for (int y = feet + 2; y >= min; y--) {
                    pos.set((cx << 4) + x, y, (cz << 4) + z);
                    MapColor block = chunk.getBlockState(pos).getMapColor(level, pos);
                    if (block == MapColor.NONE) {
                        gap = true;
                    } else if (gap) {
                        colour = MapMath.cave(block.col, feet - 1 - y);
                        break;
                    }
                }
                out[z * 16 + x] = colour;
            }
        }
        return out;
    }
}
