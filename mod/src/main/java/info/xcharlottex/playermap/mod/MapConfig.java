package info.xcharlottex.playermap.mod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Saved in config/player-map.json */
final class MapConfig {

    /** Blocks across the map at each zoom level. */
    static final int[] ZOOMS = {32, 48, 64, 96, 128};

    boolean enabled = true;
    // 0 top left, 1 top right, 2 bottom right, 3 bottom left
    int corner = 0;
    int size = 90;
    int zoom = 2;
    boolean rotate = true;
    boolean showCoords = true;
    boolean players = true;
    boolean mobs = true;
    boolean caves = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("player-map.json");
    }

    static MapConfig load() {
        try {
            Path file = file();
            if (Files.exists(file)) {
                MapConfig config = GSON.fromJson(Files.readString(file), MapConfig.class);
                if (config != null) return config.tidy();
            }
        } catch (IOException | RuntimeException ignored) {
            // a broken file just goes back to the defaults
        }
        MapConfig fresh = new MapConfig();
        fresh.save();
        return fresh;
    }

    void save() {
        try {
            Files.writeString(file(), GSON.toJson(this));
        } catch (IOException ignored) {
        }
    }

    // keeps hand-edited values sensible
    private MapConfig tidy() {
        corner = Math.clamp(corner, 0, 3);
        size = Math.clamp(size, 60, 160);
        zoom = Math.clamp(zoom, 0, ZOOMS.length - 1);
        return this;
    }
}
