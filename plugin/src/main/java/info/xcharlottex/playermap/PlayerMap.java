package info.xcharlottex.playermap;

import com.destroystokyo.paper.event.player.PlayerSetSpawnEvent;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/** Tells the Player Map mod what this server allows, and where your bed and homes are. */
public final class PlayerMap extends JavaPlugin implements Listener {

    static final String CHANNEL = "playermap:rules";
    static final String BED_CHANNEL = "playermap:bed";

    private final Homes homes = new Homes(this);

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getMessenger().registerOutgoingPluginChannel(this, CHANNEL);
        getServer().getMessenger().registerOutgoingPluginChannel(this, BED_CHANNEL);
        getServer().getMessenger().registerOutgoingPluginChannel(this, Homes.CHANNEL);
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(new MenuListener(), this);
        PluginCommand command = getCommand("playermap");
        if (command != null) command.setExecutor(new MapCommand(this));
        sendAll();
        // homes can change at any time, so look every two seconds
        getServer().getScheduler().runTaskTimer(this, () -> getServer().getOnlinePlayers().forEach(this::sendHomes), 40, 40);
    }

    /** The rules for a world, before permissions. */
    Rules rules(World world) {
        Rules everywhere = Rules.from(getConfig(), Rules.ALL);
        return Rules.from(getConfig().getConfigurationSection("worlds." + world.getName()), everywhere);
    }

    boolean hasMod(Player player) {
        return player.getListeningPluginChannels().contains(CHANNEL);
    }

    List<Player> withMod() {
        return getServer().getOnlinePlayers().stream().filter(this::hasMod).map(p -> (Player) p).toList();
    }

    void send(Player player) {
        if (!player.isOnline() || !hasMod(player)) return;
        Rules rules = rulesFor(player);
        player.sendPluginMessage(this, CHANNEL, rules.message());
        // versions before 0.8.0 don't have the compass
        if (rules.compass() && player.getListeningPluginChannels().contains(BED_CHANNEL)) sendBed(player);
    }

    private Rules rulesFor(Player player) {
        return player.hasPermission("playermap.see.all") ? Rules.ALL : rules(player.getWorld());
    }

    private void sendHomes(Player player) {
        homes.send(player, rulesFor(player).homes());
    }

    // false so it doesn't load the chunk your bed is in
    private void sendBed(Player player) {
        Location bed = player.getRespawnLocation(false);
        player.sendPluginMessage(this, BED_CHANNEL, bed == null || bed.getWorld() == null ? BedSpot.NONE
                : BedSpot.message(bed.getWorld().getKey().toString(), bed.getBlockX(), bed.getBlockY(), bed.getBlockZ()));
    }

    private void sendSoon(Player player) {
        getServer().getScheduler().runTask(this, () -> send(player));
    }

    void sendAll() {
        getServer().getOnlinePlayers().forEach(this::send);
    }

    void reload() {
        reloadConfig();
        sendAll();
    }

    /** Changes a rule for the whole server and tells everyone's map straight away. */
    void set(String rule, boolean allowed) {
        getConfig().set(rule, allowed);
        saveConfig();
        sendAll();
    }

    // a second later, so permission plugins are ready
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        getServer().getScheduler().runTaskLater(this, () -> send(event.getPlayer()), 20);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        homes.forget(event.getPlayer());
    }

    @EventHandler
    public void onRegister(PlayerRegisterChannelEvent event) {
        if (event.getChannel().equals(Homes.CHANNEL)) homes.forget(event.getPlayer());
        if (event.getChannel().equals(CHANNEL) || event.getChannel().equals(BED_CHANNEL)) sendSoon(event.getPlayer());
    }

    // this fires just before it changes
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBed(PlayerSetSpawnEvent event) {
        sendSoon(event.getPlayer());
    }

    // a broken bed is forgotten when you respawn
    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        sendSoon(event.getPlayer());
    }

    @EventHandler
    public void onWorld(PlayerChangedWorldEvent event) {
        send(event.getPlayer());
    }
}
