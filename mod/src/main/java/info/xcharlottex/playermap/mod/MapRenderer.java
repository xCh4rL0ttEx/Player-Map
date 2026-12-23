package info.xcharlottex.playermap.mod;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Draws the map, the dots on it and the text under it. */
final class MapRenderer {

    private static final Identifier TEXTURE = PlayerMapMod.id("minimap");
    private static final int MARGIN = 6;
    private static final int BORDER = 2;
    private static final int PLAYER = 0xFFFFFFFF;
    private static final int HOSTILE = 0xFFE04848;
    private static final int FRIENDLY = 0xFF5BD65B;
    // mobs far above or below you are left out
    private static final int MOB_HEIGHT = 16;

    private DynamicTexture texture;
    private MapTiles uploaded;
    private String note = "";
    private long noteUntil;

    /** Shows a short message under the map. */
    void say(String text) {
        note = text;
        noteUntil = System.currentTimeMillis() + 2000;
    }

    private void upload(Minecraft mc, MapTiles tiles) {
        if (texture == null) {
            texture = new DynamicTexture(() -> "Player Map", new NativeImage(MapTiles.SIZE, MapTiles.SIZE, true));
            mc.getTextureManager().register(TEXTURE, texture);
        }
        if (!tiles.takeChanged() && uploaded == tiles) return;
        uploaded = tiles;
        NativeImage image = texture.getPixels();
        for (int y = 0; y < MapTiles.SIZE; y++) {
            for (int x = 0; x < MapTiles.SIZE; x++) image.setPixel(x, y, tiles.pixels[y * MapTiles.SIZE + x]);
        }
        texture.upload();
    }

    void draw(GuiGraphicsExtractor g, Minecraft mc, MapConfig c, ServerRules rules, MapScanner scanner, float partial) {
        LocalPlayer player = mc.player;
        MapTiles tiles = scanner.shown();
        upload(mc, tiles);

        boolean noteShown = System.currentTimeMillis() < noteUntil;
        int lines = (c.showCoords ? 1 : 0) + (noteShown ? 1 : 0);
        int full = c.size + BORDER * 2;
        boolean right = c.corner == 1 || c.corner == 2;
        boolean bottom = c.corner >= 2;
        int left = right ? g.guiWidth() - MARGIN - full : MARGIN;
        int top = bottom ? g.guiHeight() - MARGIN - full - lines * 10 : MARGIN;

        g.fill(left, top, left + full, top + full, 0xFF2B2B2B);
        int x = left + BORDER;
        int y = top + BORDER;
        g.fill(x, y, x + c.size, y + c.size, 0xFF101010);

        Vec3 at = player.getPosition(partial);
        float facing = MapMath.facing(player.getViewYRot(partial));
        float turn = c.rotate ? -facing : 0;
        float scale = c.size / (float) MapConfig.ZOOMS[c.zoom];
        float half = c.size / 2f;

        g.enableScissor(x, y, x + c.size, y + c.size);
        g.pose().pushMatrix();
        g.pose().translate(x + half, y + half);
        g.pose().rotate(turn);
        g.pose().scale(scale, scale);
        g.pose().translate((float) (tiles.originX - at.x), (float) (tiles.originZ - at.z));
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, 0, 0, 0, 0,
                MapTiles.SIZE, MapTiles.SIZE, MapTiles.SIZE, MapTiles.SIZE);
        g.pose().popMatrix();
        dots(g, mc, c, rules, at, partial, x + half, y + half, turn, scale);
        g.disableScissor();

        arrow(g, x + half, y + half, c.rotate ? 0 : facing);
        compass(g, mc.font, x + half, y + half, half, turn);

        int middle = left + full / 2;
        int textY = top + full + 2;
        if (c.showCoords) {
            text(g, mc.font, player.getBlockX() + ", " + player.getBlockY() + ", " + player.getBlockZ(), middle, textY, left, full, right);
            textY += 10;
        }
        if (noteShown) text(g, mc.font, note, middle, textY, left, full, right);
    }

    // centred under the map, but never off the side of the screen
    private void text(GuiGraphicsExtractor g, Font font, String text, int middle, int y, int left, int full, boolean right) {
        int w = font.width(text);
        int x = middle - w / 2;
        if (w > full) x = right ? left + full - w : left;
        g.text(font, text, x, y, 0xFFFFFFFF, true);
    }

    private void dots(GuiGraphicsExtractor g, Minecraft mc, MapConfig c, ServerRules rules, Vec3 at, float partial,
                      float middleX, float middleY, float turn, float scale) {
        boolean players = c.players && rules.players();
        boolean mobs = c.mobs && rules.mobs();
        if (!players && !mobs) return;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == mc.player || !(entity instanceof LivingEntity) || entity instanceof ArmorStand) continue;
            // sneaking and invisible players stay hidden, like their name tags
            if (entity.isInvisible() || entity.isSpectator()) continue;
            int colour;
            if (entity instanceof Player) {
                if (!players || entity.isCrouching()) continue;
                colour = PLAYER;
            } else {
                if (!mobs || Math.abs(entity.getY() - at.y) > MOB_HEIGHT) continue;
                colour = entity instanceof Enemy ? HOSTILE : FRIENDLY;
            }
            Vec3 there = entity.getPosition(partial);
            float[] p = MapMath.turn((float) (there.x - at.x) * scale, (float) (there.z - at.z) * scale, turn);
            int px = Math.round(middleX + p[0]);
            int py = Math.round(middleY + p[1]);
            int r = entity instanceof Player ? 2 : 1;
            g.fill(px - r - 1, py - r - 1, px + r + 1, py + r + 1, 0xFF000000);
            g.fill(px - r, py - r, px + r, py + r, colour);
        }
    }

    private void arrow(GuiGraphicsExtractor g, float x, float y, float angle) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().rotate(angle);
        g.pose().scale(0.5f, 0.5f);
        for (int row = 0; row < 7; row++) g.fill(-row - 1, row * 2 - 9, row + 1, row * 2 - 5, 0xFF000000);
        for (int row = 0; row < 5; row++) g.fill(-row - 1, row * 2 - 6, row + 1, row * 2 - 4, 0xFFFFFFFF);
        g.pose().popMatrix();
    }

    private void compass(GuiGraphicsExtractor g, Font font, float x, float y, float half, float turn) {
        String[] names = {"N", "E", "S", "W"};
        int[][] ways = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        for (int i = 0; i < 4; i++) {
            float[] way = MapMath.turn(ways[i][0], ways[i][1], turn);
            float[] p = MapMath.edge(way[0], way[1], half - 5);
            g.text(font, names[i], Math.round(x + p[0] - font.width(names[i]) / 2f), Math.round(y + p[1] - 4),
                    i == 0 ? 0xFFFF5555 : 0xFFFFFFFF, true);
        }
    }
}
