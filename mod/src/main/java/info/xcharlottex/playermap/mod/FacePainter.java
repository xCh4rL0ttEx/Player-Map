package info.xcharlottex.playermap.mod;

import java.util.List;

/** Paints a mob's face from the front. No Minecraft code in here, so it can be tested. */
final class FacePainter {

    /** Pixels across a face. */
    static final int SIZE = 16;

    private FacePainter() {
    }

    /** One corner of a side: where it is on the model, and on the texture from 0 to 1. */
    record Corner(float x, float y, float z, float u, float v) {
    }

    /** The part of the model to paint. The front is towards minus z. */
    record Shape(List<Corner[]> sides, float left, float top, float width) {
    }

    /** Null if nothing shows, like when the texture doesn't fit the model. */
    static int[] paint(Shape shape, int[] texture, int texWidth, int texHeight) {
        int[] out = new int[SIZE * SIZE];
        float[] depth = new float[SIZE * SIZE];
        java.util.Arrays.fill(depth, Float.MAX_VALUE);
        int painted = 0;
        for (Corner[] side : shape.sides()) {
            Corner a = side[0];
            float x1 = side[1].x() - a.x(), y1 = side[1].y() - a.y();
            float x2 = side[3].x() - a.x(), y2 = side[3].y() - a.y();
            float area = x1 * y2 - x2 * y1;
            // edge on, so it can't be seen from the front
            if (Math.abs(area) < 1e-6f) continue;
            for (int i = 0; i < out.length; i++) {
                float x = shape.left() + (i % SIZE + 0.5f) / SIZE * shape.width() - a.x();
                float y = shape.top() + (i / SIZE + 0.5f) / SIZE * shape.width() - a.y();
                float s = (x * y2 - x2 * y) / area;
                float t = (x1 * y - x * y1) / area;
                if (s < 0 || s >= 1 || t < 0 || t >= 1) continue;
                float z = mix(a.z(), side[1].z(), side[3].z(), s, t);
                if (z >= depth[i]) continue;
                int u = pixel(mix(a.u(), side[1].u(), side[3].u(), s, t), texWidth);
                int v = pixel(mix(a.v(), side[1].v(), side[3].v(), s, t), texHeight);
                int colour = texture[v * texWidth + u];
                if (colour >>> 24 < 32) continue;
                if (out[i] == 0) painted++;
                out[i] = 0xFF000000 | colour;
                depth[i] = z;
            }
        }
        return painted < out.length / 10 ? null : out;
    }

    private static float mix(float a, float b, float c, float s, float t) {
        return a + (b - a) * s + (c - a) * t;
    }

    private static int pixel(float at, int size) {
        return Math.max(0, Math.min(size - 1, (int) Math.floor(at * size)));
    }
}
