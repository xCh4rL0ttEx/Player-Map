package info.xcharlottex.playermap.mod;

/** The sums behind the map. No Minecraft code in here, so it can be tested. */
final class MapMath {

    private MapMath() {
    }

    /** Lighter when the ground goes up to the south, darker when it drops, so hills stand out. */
    static int shade(int rgb, int height, int heightNorth) {
        float light = height > heightNorth ? 1f : height < heightNorth ? 0.72f : 0.86f;
        return dim(rgb, light);
    }

    /** Deeper water is darker. */
    static int water(int rgb, int depth) {
        return dim(rgb, 1f - Math.min(depth, 12) * 0.045f);
    }

    /** Cave floors get darker the further below you they are. */
    static int cave(int rgb, int below) {
        return dim(rgb, 1f - Math.min(Math.max(below, 0), 24) * 0.028f);
    }

    /** Scales the colour and makes it solid. */
    static int dim(int rgb, float light) {
        int r = Math.round(((rgb >> 16) & 0xFF) * light);
        int g = Math.round(((rgb >> 8) & 0xFF) * light);
        int b = Math.round((rgb & 0xFF) * light);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** Which way the arrow points on a north-up map, in radians clockwise from up. */
    static float facing(float yaw) {
        return (float) Math.toRadians(yaw + 180);
    }

    /** Turns a point clockwise around 0, 0. */
    static float[] turn(float x, float y, float angle) {
        float sin = (float) Math.sin(angle);
        float cos = (float) Math.cos(angle);
        return new float[]{x * cos - y * sin, x * sin + y * cos};
    }

    /** Pushes a direction out to the edge of a square, half is half its width. */
    static float[] edge(float x, float y, float half) {
        float most = Math.max(Math.abs(x), Math.abs(y));
        if (most == 0) return new float[]{0, 0};
        return new float[]{x / most * half, y / most * half};
    }

    /** Pulls a point back to the edge of a square if it's outside, keeping its direction. */
    static float[] keepIn(float[] p, float half) {
        return Math.max(Math.abs(p[0]), Math.abs(p[1])) <= half ? p : edge(p[0], p[1], half);
    }

    /** Black on light colours and white on dark ones. */
    static int textOn(int rgb) {
        int light = ((rgb >> 16) & 0xFF) * 299 + ((rgb >> 8) & 0xFF) * 587 + (rgb & 0xFF) * 114;
        return light > 140_000 ? 0xFF000000 : 0xFFFFFFFF;
    }

    /** Chunk offsets, closest first. */
    static int[][] spiral(int radius) {
        int side = radius * 2 + 1;
        int[][] all = new int[side * side][];
        for (int i = 0; i < all.length; i++) all[i] = new int[]{i % side - radius, i / side - radius};
        java.util.Arrays.sort(all, java.util.Comparator.comparingInt(o -> o[0] * o[0] + o[1] * o[1]));
        return all;
    }
}
