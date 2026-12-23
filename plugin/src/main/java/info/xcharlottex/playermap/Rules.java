package info.xcharlottex.playermap;

import org.bukkit.configuration.ConfigurationSection;

/** What the map can show. */
record Rules(boolean map, boolean players, boolean mobs, boolean caves) {

    static final Rules ALL = new Rules(true, true, true, true);

    /** Reads the rules, using the other ones for anything missing. */
    static Rules from(ConfigurationSection config, Rules other) {
        if (config == null) return other;
        return new Rules(
                config.getBoolean("map", other.map),
                config.getBoolean("players", other.players),
                config.getBoolean("mobs", other.mobs),
                config.getBoolean("caves", other.caves));
    }

    /** One byte, a bit for each thing that's allowed. The mod reads them in the same order. */
    byte[] message() {
        return new byte[]{(byte) ((map ? 1 : 0) | (players ? 2 : 0) | (mobs ? 4 : 0) | (caves ? 8 : 0))};
    }
}
