package info.xcharlottex.playermap.mod;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Makes a small face for each kind of mob, from its own model and texture in the game. */
final class MobFaces {

    private static final Set<String> HEADS = Set.of("head", "center_head");
    /** Their eyes are on the sides, so they're shown from the side. */
    private static final Set<String> SIDEWAYS = Set.of("horse", "donkey", "mule",
            "skeleton_horse", "zombie_horse", "camel", "camel_husk");
    private static final Set<String> FISH = Set.of("cod", "salmon", "tropical_fish");
    /** Tall heads that look better whole. */
    private static final Set<String> UNCUT = Set.of("goat", "parrot");
    private static final Identifier DRAGON = Identifier.withDefaultNamespace("textures/entity/enderdragon/dragon.png");
    /** Wolves get angry and mobs get renamed, so look again now and then. */
    private static final long LOOK_AGAIN = 2000;

    /** The renderer changes when the resource pack does. The face is null if one can't be made. */
    private record Face(Object renderer, Identifier id) {
    }

    private record Seen(Identifier face, long until) {
    }

    private final Map<String, Face> faces = new HashMap<>();
    private final Map<Integer, Seen> seen = new HashMap<>();
    private boolean madeOne;
    private int made;

    /** Making a face takes a moment, so only one is made each frame. */
    void newFrame() {
        madeOne = false;
        if (seen.size() > 500) seen.clear();
    }

    void clear() {
        seen.clear();
    }

    /** The resource pack changed, so start again. The old pictures go once nothing is using them. */
    private void reset(Minecraft mc) {
        List<Identifier> old = faces.values().stream().map(Face::id).filter(Objects::nonNull).toList();
        faces.clear();
        seen.clear();
        mc.schedule(() -> old.forEach(mc.getTextureManager()::release));
    }

    private static Identifier name(LivingEntity mob) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
    }

    /** The texture to draw, or null to use a dot. */
    Identifier get(Minecraft mc, LivingEntity mob) {
        long now = System.currentTimeMillis();
        Seen last = seen.get(mob.getId());
        if (last != null && now < last.until) return last.face;
        try {
            EntityRenderer<?, ?> renderer = mc.getEntityRenderDispatcher().getRenderer(mob);
            Identifier texture = texture(renderer, mob);
            String key = name(mob) + " " + texture;
            Face face = faces.get(key);
            if (face == null || face.renderer != renderer) {
                if (madeOne) return null;
                madeOne = true;
                if (face != null) reset(mc);
                face = new Face(renderer, texture == null ? null : make(mc, renderer, mob, texture));
                faces.put(key, face);
            }
            seen.put(mob.getId(), new Seen(face.id, now + LOOK_AGAIN));
            return face.id;
        } catch (RuntimeException e) {
            // a mob from another mod might not work, so leave it as a dot
            seen.put(mob.getId(), new Seen(null, Long.MAX_VALUE));
            return null;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Identifier texture(EntityRenderer<?, ?> renderer, LivingEntity mob) {
        if (renderer instanceof LivingEntityRenderer living) {
            LivingEntityRenderState state = (LivingEntityRenderState) living.createRenderState(mob, 1f);
            // babies use the grown up face
            state.isBaby = false;
            return living.getTextureLocation(state);
        }
        return name(mob).getPath().equals("ender_dragon") ? DRAGON : null;
    }

    private Identifier make(Minecraft mc, EntityRenderer<?, ?> renderer, LivingEntity mob, Identifier texture) {
        ModelPart model = model(mc, renderer, mob, texture);
        if (model == null) return null;
        int[] face;
        try (InputStream in = mc.getResourceManager().getResourceOrThrow(texture).open(); NativeImage image = NativeImage.read(in)) {
            int width = image.getWidth();
            int height = image.getHeight();
            int[] pixels = new int[width * height];
            for (int i = 0; i < pixels.length; i++) pixels[i] = image.getPixel(i % width, i / width);
            face = FacePainter.paint(shape(model, name(mob).getPath()), pixels, width, height);
        } catch (IOException e) {
            return null;
        }
        if (face == null) return null;
        NativeImage image = new NativeImage(FacePainter.SIZE, FacePainter.SIZE, true);
        for (int i = 0; i < face.length; i++) image.setPixel(i % FacePainter.SIZE, i / FacePainter.SIZE, face[i]);
        Identifier id = PlayerMapMod.id("face/" + made++);
        DynamicTexture picture = new DynamicTexture(() -> "Player Map face", image);
        mc.getTextureManager().register(id, picture);
        picture.upload();
        return id;
    }

    private static ModelPart model(Minecraft mc, EntityRenderer<?, ?> renderer, LivingEntity mob, Identifier texture) {
        try {
            // a fresh one, as the renderer's own is mid-animation and might be the baby's
            return mc.getEntityModels().bakeLayer(new ModelLayerLocation(name(mob).withPath(layer(name(mob).getPath(), texture)), "main"));
        } catch (RuntimeException e) {
            return renderer instanceof LivingEntityRenderer<?, ?, ?> living ? living.getModel().root() : null;
        }
    }

    // these two have a model for each size
    private static String layer(String mob, Identifier texture) {
        if (mob.equals("tropical_fish")) return texture.getPath().contains("tropical_b") ? "tropical_fish_large" : "tropical_fish_small";
        return mob.equals("pufferfish") ? "pufferfish_big" : mob;
    }

    private record Box(ModelPart.Cube cube, List<FacePainter.Corner[]> sides, String path) {
    }

    /** The head, or the whole mob if it doesn't have one, like slimes and fish. */
    static FacePainter.Shape shape(ModelPart root, String mob) {
        boolean fish = FISH.contains(mob);
        boolean sideways = fish || SIDEWAYS.contains(mob);
        List<Box> all = new ArrayList<>();
        root.visit(new PoseStack(), (pose, path, index, cube) -> {
            List<FacePainter.Corner[]> sides = new ArrayList<>();
            for (ModelPart.Polygon polygon : cube.polygons) {
                FacePainter.Corner[] corners = new FacePainter.Corner[polygon.vertices().length];
                for (int i = 0; i < corners.length; i++) {
                    ModelPart.Vertex at = polygon.vertices()[i];
                    Vector3f p = pose.pose().transformPosition(at.worldX(), at.worldY(), at.worldZ(), new Vector3f());
                    corners[i] = new FacePainter.Corner(sideways ? p.z : p.x, p.y, sideways ? p.x : p.z, at.u(), at.v());
                }
                sides.add(corners);
            }
            all.add(new Box(cube, sides, path));
        });
        List<Box> head = all.stream().filter(box -> {
            for (String part : box.path.split("/")) if (HEADS.contains(part)) return true;
            return false;
        }).toList();
        List<Box> used = fish || head.isEmpty() ? all : head;

        List<FacePainter.Corner[]> sides = new ArrayList<>();
        for (Box box : used) sides.addAll(box.sides);

        // the picture is centred on the biggest box, but these need all of them
        List<FacePainter.Corner[]> frame = sides;
        if (!fish && !mob.equals("magma_cube") && !mob.startsWith("camel")) {
            Box main = null;
            for (Box box : used) if (main == null || volume(box.cube) > volume(main.cube)) main = box;
            if (main != null) frame = main.sides;
        }
        float left = Float.MAX_VALUE, top = Float.MAX_VALUE, right = -Float.MAX_VALUE, bottom = -Float.MAX_VALUE;
        for (FacePainter.Corner[] side : frame) {
            for (FacePainter.Corner corner : side) {
                left = Math.min(left, corner.x());
                right = Math.max(right, corner.x());
                top = Math.min(top, corner.y());
                bottom = Math.max(bottom, corner.y());
            }
        }
        float width = right - left;
        float height = bottom - top;
        // slightly tall heads and long necks have the face at the top, so the rest is cut off
        boolean cut = !sideways && !UNCUT.contains(mob) && height > width && (height < width * 1.55f || height > width * 2.1f);
        float size = cut ? width : Math.max(width, height);
        if (fish) return new FacePainter.Shape(sides, left, top - (size * 0.6f - height) / 2, size * 0.6f);
        if (mob.startsWith("camel")) return new FacePainter.Shape(sides, left, top, size * 0.6f);
        return new FacePainter.Shape(sides, left - (size - width) / 2, cut ? top : top - (size - height) / 2, size);
    }

    private static float volume(ModelPart.Cube cube) {
        return (cube.maxX - cube.minX) * (cube.maxY - cube.minY) * (cube.maxZ - cube.minZ);
    }
}
