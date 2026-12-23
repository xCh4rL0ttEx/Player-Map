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
import java.io.IOException;
import java.net.URL;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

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

    private static BufferedImage texture(String name) throws IOException {
        for (String folder : List.of(name, name.replaceAll("^.*_", ""), name.replaceAll("_.*$", ""))) {
            for (String end : List.of("", "_temperate", "_brown", "_red", "_blue", "_leucistic", "_healthy", "_normal", "_tabby", "_creamy")) {
                URL url = FaceTest.class.getResource("/assets/minecraft/textures/entity/" + folder + "/" + name + end + ".png");
                if (url != null) return ImageIO.read(url);
            }
        }
        return null;
    }

    // uses the game's own models and textures
    @Test
    void realMobsHaveFaces() throws IOException {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Map<String, LayerDefinition> models = new TreeMap<>();
        for (Map.Entry<ModelLayerLocation, LayerDefinition> entry : LayerDefinitions.createRoots().entrySet()) {
            if (entry.getKey().layer().equals("main")) models.put(entry.getKey().model().getPath(), entry.getValue());
        }
        Map<String, int[]> faces = new TreeMap<>();
        for (Map.Entry<String, LayerDefinition> entry : models.entrySet()) {
            BufferedImage image = texture(entry.getKey());
            if (image == null) {
                System.out.println("NOTEX " + entry.getKey());
                continue;
            }
            int width = image.getWidth();
            int height = image.getHeight();
            int[] face = FacePainter.paint(MobFaces.shape(entry.getValue().bakeRoot()), image.getRGB(0, 0, width, height, null, 0, width), width, height);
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
        for (String mob : List.of("zombie", "creeper", "skeleton", "spider", "enderman", "cow", "pig", "sheep", "slime")) {
            assertTrue(faces.containsKey(mob), mob);
        }
    }
}
