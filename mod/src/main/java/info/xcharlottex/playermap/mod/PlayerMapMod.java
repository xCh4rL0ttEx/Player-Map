package info.xcharlottex.playermap.mod;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;

public final class PlayerMapMod implements ClientModInitializer {

    static final String ID = "playermap";

    private final MapConfig config = MapConfig.load();
    private final MapScanner scanner = new MapScanner();
    private final MapRenderer renderer = new MapRenderer();
    private ServerRules rules = ServerRules.ALL;
    private ClientLevel level;

    private KeyMapping toggle;
    private KeyMapping zoomIn;
    private KeyMapping zoomOut;
    private KeyMapping move;
    private KeyMapping rotate;
    private KeyMapping radar;
    private KeyMapping caves;

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(id("main"));
        toggle = key("toggle", InputConstants.KEY_M, category);
        zoomIn = key("zoom_in", InputConstants.KEY_EQUALS, category);
        zoomOut = key("zoom_out", InputConstants.KEY_MINUS, category);
        move = key("move", InputConstants.KEY_B, category);
        rotate = key("rotate", InputConstants.KEY_N, category);
        radar = key("radar", InputConstants.KEY_H, category);
        caves = key("caves", InputConstants.KEY_V, category);

        PayloadTypeRegistry.clientboundPlay().register(ServerRules.TYPE, ServerRules.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(ServerRules.TYPE, (sent, context) -> rules = sent);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> rules = ServerRules.ALL));

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.addLast(id("minimap"), (graphics, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!config.enabled || !rules.map() || mc.player == null || mc.level == null) return;
            renderer.draw(graphics, mc, config, rules, scanner, delta.getGameTimeDeltaPartialTick(false));
        });
    }

    private static KeyMapping key(String name, int key, KeyMapping.Category category) {
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.playermap." + name, InputConstants.Type.KEYBOARD, key, category));
    }

    private void tick(Minecraft mc) {
        keys();
        // new world or dimension, so start the map again
        if (mc.level != level) {
            level = mc.level;
            scanner.clear();
        }
        if (mc.level == null || mc.player == null || !config.enabled || !rules.map()) return;
        scanner.tick(mc.level, mc.player, config.caves && rules.caves());
    }

    private void keys() {
        while (toggle.consumeClick()) {
            config.enabled = !config.enabled;
            config.save();
        }
        while (zoomIn.consumeClick()) zoom(-1);
        while (zoomOut.consumeClick()) zoom(1);
        while (move.consumeClick()) {
            config.corner = (config.corner + 1) % 4;
            config.save();
        }
        while (rotate.consumeClick()) {
            config.rotate = !config.rotate;
            done(config.rotate ? "Turns with you" : "North is up");
        }
        while (radar.consumeClick()) radar();
        while (caves.consumeClick()) {
            config.caves = !config.caves;
            done(!rules.caves() ? "Caves are off here" : config.caves ? "Caves on" : "Caves off");
        }
    }

    private void zoom(int by) {
        config.zoom = Math.clamp(config.zoom + by, 0, MapConfig.ZOOMS.length - 1);
        done(MapConfig.ZOOMS[config.zoom] + " blocks");
    }

    // both, then only players, then nothing
    private void radar() {
        if (config.players && config.mobs) config.mobs = false;
        else if (config.players) config.players = false;
        else config.players = config.mobs = true;
        if (!rules.players() && !rules.mobs()) done("Off on this server");
        else done(config.mobs ? "Players and mobs" : config.players ? "Players only" : "Players and mobs off");
    }

    private void done(String text) {
        renderer.say(text);
        config.save();
    }
}
