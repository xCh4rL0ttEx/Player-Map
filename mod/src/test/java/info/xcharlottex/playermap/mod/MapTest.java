package info.xcharlottex.playermap.mod;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapTest {

    private static int[] tile(int colour) {
        int[] all = new int[256];
        Arrays.fill(all, colour);
        return all;
    }

    private static int at(MapTiles tiles, int x, int z) {
        return tiles.pixels[(z - tiles.originZ) * MapTiles.SIZE + x - tiles.originX];
    }

    @Test
    void chunksLandInTheRightPlace() {
        MapTiles tiles = new MapTiles();
        tiles.centre(-5, 20);
        tiles.put(-1, 1, tile(7));
        assertEquals(7, at(tiles, -1, 16));
        assertEquals(7, at(tiles, -16, 31));
        assertEquals(0, at(tiles, 0, 16));
        assertEquals(0, at(tiles, -1, 15));
    }

    @Test
    void walkingKeepsTheMap() {
        MapTiles tiles = new MapTiles();
        tiles.centre(0, 0);
        tiles.put(0, 0, tile(9));
        for (int x = 0; x < 90; x++) tiles.centre(x, -x);
        assertEquals(9, at(tiles, 8, 8));
        // far away chunks are forgotten
        tiles.centre(1000, 0);
        tiles.centre(0, 0);
        assertEquals(0, at(tiles, 8, 8));
    }

    @Test
    void alwaysEnoughMapWhenZoomedOut() {
        MapTiles tiles = new MapTiles();
        double corner = 128 / 2.0 * Math.sqrt(2);
        for (int x = -300; x < 300; x++) {
            tiles.centre(x, x / 2);
            assertTrue(x - tiles.originX >= corner && tiles.originX + MapTiles.SIZE - x >= corner);
        }
    }

    @Test
    void onlyUploadsWhenChanged() {
        MapTiles tiles = new MapTiles();
        tiles.centre(0, 0);
        assertTrue(tiles.takeChanged());
        tiles.put(0, 0, tile(3));
        assertTrue(tiles.takeChanged());
        tiles.put(0, 0, tile(3));
        assertFalse(tiles.takeChanged());
    }

    @Test
    void arrowPointsTheRightWay() {
        // yaw 180 is north, -90 is east, 0 is south, 90 is west
        assertArrayEquals(new float[]{0, -1}, MapMath.turn(0, -1, MapMath.facing(180)), 0.001f);
        assertArrayEquals(new float[]{1, 0}, MapMath.turn(0, -1, MapMath.facing(-90)), 0.001f);
        assertArrayEquals(new float[]{0, 1}, MapMath.turn(0, -1, MapMath.facing(0)), 0.001f);
        assertArrayEquals(new float[]{-1, 0}, MapMath.turn(0, -1, MapMath.facing(90)), 0.001f);
        // facing east with a turning map puts east at the top
        assertArrayEquals(new float[]{0, -1}, MapMath.turn(1, 0, -MapMath.facing(-90)), 0.001f);
    }

    @Test
    void lettersSitOnTheEdge() {
        assertArrayEquals(new float[]{40, -20}, MapMath.edge(2, -1, 40), 0.001f);
    }

    @Test
    void readsTheBedFromThePlugin() {
        byte[] message = {0, 0, 0, 10, 0, 0, 0, 64, -1, -1, -1, -20, 'a', ':', 'b'};
        assertEquals(new BedSpot("a:b", 10, 64, -20), BedSpot.read(message));
        assertNull(BedSpot.read(new byte[0]));
    }

    @Test
    void remembersTheBed() {
        BedSpot bed = new BedSpot("minecraft:overworld", 10, 64, -20);
        assertEquals(bed, BedSpot.parse(bed.text()));
        assertNull(BedSpot.parse("minecraft:overworld 10 x 5"));
        assertNull(BedSpot.parse(null));
    }

    @Test
    void coloursAreSolidAndShaded() {
        assertEquals(0xFFFFFFFF, MapMath.shade(0xFFFFFF, 5, 4));
        assertEquals(0xFFB8B8B8, MapMath.shade(0xFFFFFF, 4, 5));
        assertTrue((MapMath.water(0x4040FF, 10) & 0xFF) < (MapMath.water(0x4040FF, 1) & 0xFF));
        assertEquals(0xFF, MapMath.cave(0x707070, 99) >>> 24);
    }

    @Test
    void closestChunksFirst() {
        int[][] order = MapMath.spiral(8);
        assertEquals(289, order.length);
        assertArrayEquals(new int[]{0, 0}, order[0]);
    }

    @Test
    void arrowColours() {
        assertEquals(0xFF8A5BC0, ArrowColour.read("#8a5bc0"));
        assertEquals(0xFF8A5BC0, ArrowColour.read(" 8A5BC0 "));
        assertEquals(0xFFFFFFFF, ArrowColour.read("purple"));
        assertEquals(0xFFFFFFFF, ArrowColour.read(null));
        assertEquals(ArrowColour.RED, ArrowColour.after("#ffffff"));
        assertEquals(ArrowColour.WHITE, ArrowColour.after("#ff7ac6"));
        // one of their own
        assertEquals(ArrowColour.WHITE, ArrowColour.after("#123456"));
    }

    @Test
    void homesComeFromThePlugin() throws Exception {
        var bytes = new java.io.ByteArrayOutputStream();
        var out = new java.io.DataOutputStream(bytes);
        out.writeShort(1);
        out.writeUTF("base");
        out.writeUTF("minecraft:the_nether");
        out.writeInt(10);
        out.writeInt(64);
        out.writeInt(-20);
        assertEquals(java.util.List.of(new HomeSpot("base", "minecraft:the_nether", 10, 64, -20)), HomeSpot.read(bytes.toByteArray()));
        assertTrue(HomeSpot.read(new byte[]{0, 0}).isEmpty());
        // cut off halfway
        assertTrue(HomeSpot.read(new byte[]{0, 5, 0}).isEmpty());
    }

    @Test
    void farMarksSitOnTheEdge() {
        assertArrayEquals(new float[]{5, -8}, MapMath.keepIn(new float[]{5, -8}, 40));
        assertArrayEquals(new float[]{40, -20}, MapMath.keepIn(new float[]{100, -50}, 40), 0.001f);
    }

    @Test
    void lettersStandOut() {
        assertEquals(0xFF000000, MapMath.textOn(0xFFFFFFFF));
        assertEquals(0xFFFFFFFF, MapMath.textOn(0xFF1A1A80));
    }
}
