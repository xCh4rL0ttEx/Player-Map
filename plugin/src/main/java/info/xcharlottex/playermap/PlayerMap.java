package info.xcharlottex.playermap;

import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/** Tells the Player Map mod what this server allows. */
public final class PlayerMap extends JavaPlugin implements Listener {

    static final String CHANNEL = "playermap:rules";

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getMessenger().registerOutgoingPluginChannel(this, CHANNEL);
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(new MenuListener(), this);
        PluginCommand command = getCommand("playermap");
        if (command != null) command.setExecutor(new MapCommand(this));
        sendAll();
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
        Rules rules = player.hasPermission("playermap.see.all") ? Rules.ALL : rules(player.getWorld());
        player.sendPluginMessage(this, CHANNEL, rules.message());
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
    public void onRegister(PlayerRegisterChannelEvent event) {
        if (event.getChannel().equals(CHANNEL)) getServer().getScheduler().runTask(this, () -> send(event.getPlayer()));
    }

    @EventHandler
    public void onWorld(PlayerChangedWorldEvent event) {
        send(event.getPlayer());
    }
}
