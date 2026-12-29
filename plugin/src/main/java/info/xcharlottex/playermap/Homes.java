package info.xcharlottex.playermap;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Sends each player their own homes from Player Homes, if it's installed. */
final class Homes {

    static final String CHANNEL = "playermap:homes";
    /** An empty list. */
    static final byte[] NONE = {0, 0};
    private static final int MOST = 200;

    private final JavaPlugin plugin;
    // what each player's map already has
    private final Map<UUID, byte[]> sent = new HashMap<>();

    Homes(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** Sends them if anything changed. */
    void send(Player player, boolean allowed) {
        if (!player.getListeningPluginChannels().contains(CHANNEL)) return;
        byte[] message = allowed ? message(homesOf(player.getUniqueId())) : NONE;
        if (Arrays.equals(message, sent.put(player.getUniqueId(), message))) return;
        player.sendPluginMessage(plugin, CHANNEL, message);
    }

    /** They left, or their mod just started listening. */
    void forget(Player player) {
        sent.remove(player.getUniqueId());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Location> homesOf(UUID player) {
        Plugin homes = plugin.getServer().getPluginManager().getPlugin("PlayerHomes");
        if (homes == null || !homes.isEnabled()) return Map.of();
        try {
            return (Map<String, Location>) homes.getClass().getMethod("homesOf", UUID.class).invoke(homes, player);
        } catch (ReflectiveOperationException e) {
            // before Player Homes 0.2.0
            return Map.of();
        }
    }

    /** How many, then the name, dimension and place of each. */
    static byte[] message(Map<String, Location> homes) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeShort(Math.min(homes.size(), MOST));
            int count = 0;
            for (Map.Entry<String, Location> home : homes.entrySet()) {
                if (count++ == MOST) break;
                Location at = home.getValue();
                out.writeUTF(home.getKey());
                out.writeUTF(at.getWorld().getKey().toString());
                out.writeInt(at.getBlockX());
                out.writeInt(at.getBlockY());
                out.writeInt(at.getBlockZ());
            }
        } catch (IOException e) {
            return NONE;
        }
        return bytes.toByteArray();
    }
}
