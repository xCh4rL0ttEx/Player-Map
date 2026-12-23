package info.xcharlottex.playermap.mod;

import net.minecraft.SharedConstants;
import net.minecraft.client.model.geom.LayerDefinitions;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FaceTest {

    private static FacePainter.Corner[] square(float size, float z) {
        return new FacePainter.Corner[]{
                new FacePainter.Corner(0, 0, z, 0, 0), new FacePainter.Corner(size, 0, z, 1, 0),
                new FacePainter.Corner(size, size, z, 1, 1), new FacePainter.Corner(0, size, z, 0, 1)};
    }

    @Test
    void paintsTheRightWayUp() {
        int[] texture = {0xFF000001, 0xFF000002, 0xFF000003, 0xFF000004};
        int[] face = FacePainter.paint(new FacePainter.Shape(List.<FacePainter.Corner[]>of(square(1, 0)), 0, 0, 1), texture, 2, 2);
        assertEquals(0xFF000001, face[0]);
        assertEquals(0xFF000002, face[15]);
        assertEquals(0xFF000003, face[240]);
        assertEquals(0xFF000004, face[255]);
    }

    @Test
    void theFrontWins() {
        FacePainter.Corner[] nose = square(0.5f, -1);
        for (List<FacePainter.Corner[]> order : List.of(List.of(nose, square(1, 0)), List.of(square(1, 0), nose))) {
            int[] face = FacePainter.paint(new FacePainter.Shape(order, 0, 0, 1), new int[]{0xFF000001, 0xFF000002}, 2, 1);
            // the nose's right half covers the left of the face
            assertEquals(0xFF000002, face[6]);
            assertEquals(0xFF000001, face[240]);
        }
    }

    @Test
    void emptyTexturesStayDots() {
        assertNull(FacePainter.paint(new FacePainter.Shape(List.<FacePainter.Corner[]>of(square(1, 0)), 0, 0, 1), new int[]{0}, 1, 1));
    }

    private static final Map<String, String> FILES = Map.of("ender_dragon", "dragon", "elder_guardian", "guardian_elder",
            "skeleton_horse", "horse_skeleton", "zombie_horse", "horse_zombie", "polar_bear", "polarbear",
            "sulfur_cube", "sulfur_cube_outer", "magma_cube", "magmacube",
            "tropical_fish_small", "tropical_a", "tropical_fish_large", "tropical_b", "pufferfish_big", "pufferfish");

    private static List<Path> textures() throws Exception {
        URI jar = FaceTest.class.getResource("/assets/minecraft/textures/entity/zombie/zombie.png").toURI();
        try (FileSystem files = FileSystems.newFileSystem(jar, Map.of()); Stream<Path> all = Files.walk(files.getPath("/assets/minecraft/textures/entity"))) {
            return all.filter(path -> path.toString().endsWith(".png")).toList();
        }
    }

    // uses the game's own models and textures
    @Test
    void realMobsHaveFaces() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Map<String, LayerDefinition> models = new TreeMap<>();
        for (Map.Entry<ModelLayerLocation, LayerDefinition> entry : LayerDefinitions.createRoots().entrySet()) {
            if (entry.getKey().layer().equals("main")) models.put(entry.getKey().model().getPath(), entry.getValue());
        }
        Map<String, int[]> faces = new TreeMap<>();
        List<String> paths = textures().stream().map(Path::toString).toList();
        for (Map.Entry<String, LayerDefinition> entry : models.entrySet()) {
            String name = entry.getKey();
            String file = FILES.getOrDefault(name, name);
            String found = paths.stream().filter(path -> !path.contains("/shield/") && !path.contains("/banner/") && path.matches(".*/" + file + "(|_(temperate|brown|red|blue|tabby|creamy|small))\\.png")).findFirst().orElse(null);
            BufferedImage image = found == null ? null : ImageIO.read(FaceTest.class.getResource(found));
            if (image == null) {
                System.out.println("NOTEX " + entry.getKey());
                continue;
            }
            int width = image.getWidth();
            int height = image.getHeight();
            int[] face = FacePainter.paint(MobFaces.shape(entry.getValue().bakeRoot(), name.replaceAll("_(small|large|big)$", "")), image.getRGB(0, 0, width, height, null, 0, width), width, height);
            if (face == null) {
                System.out.println("NOFACE " + entry.getKey());
                continue;
            }
            faces.put(entry.getKey(), face);
            BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            out.setRGB(0, 0, 16, 16, face, 0, 16);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(out, "png", bytes);
            System.out.println("FACE " + entry.getKey() + " " + Base64.getEncoder().encodeToString(bytes.toByteArray()));
        }
        for (String mob : List.of("zombie", "creeper", "skeleton", "spider", "enderman", "cow", "pig", "sheep", "slime", "horse", "cod",
                "ender_dragon", "elder_guardian", "wither", "warden", "villager")) {
            assertTrue(faces.containsKey(mob), mob);
        }
    }
}
