package info.xcharlottex.playermap

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack

/** The /playermap menu. Click something to allow or block it. */
internal class MapMenu(private val plugin: PlayerMap, private val viewer: Player) : InventoryHolder {

    private class Choice(val slot: Int, val rule: String, val icon: Material, val name: String, val about: String)

    private val choices = listOf(
        Choice(10, "map", Material.FILLED_MAP, "Map", "The whole map"),
        Choice(11, "players", Material.PLAYER_HEAD, "Players", "Dots for other players"),
        Choice(12, "mobs", Material.ZOMBIE_HEAD, "Mobs", "Dots for mobs"),
        Choice(14, "caves", Material.POINTED_DRIPSTONE, "Caves", "The map underground and in the Nether"),
        Choice(15, "compass", Material.COMPASS, "Compass", "Points to world spawn or their bed"),
        Choice(16, "clock", Material.CLOCK, "Clock", "The time of day"),
        Choice(21, "homes", Material.RED_BED, "Homes", "Their own homes from Player Homes"),
        Choice(23, "waypoints", Material.LODESTONE, "Waypoints", "From the Player Waypoints mod"),
    )

    private val menu: Inventory = Bukkit.createInventory(this, 45, Component.text("Player Map"))

    override fun getInventory() = menu

    fun open() {
        fill()
        viewer.openInventory(menu)
    }

    private fun allowed(choice: Choice) = plugin.config.getBoolean(choice.rule, true)

    private fun fill() {
        for (choice in choices) {
            val on = allowed(choice)
            menu.setItem(choice.slot, item(choice.icon, choice.name, if (on) NamedTextColor.GREEN else NamedTextColor.RED,
                choice.about, if (on) "Allowed" else "Blocked", "", "Click to ${if (on) "block" else "allow"}"))
        }
        val worlds = plugin.config.getConfigurationSection("worlds")?.getKeys(false).orEmpty()
        menu.setItem(40, item(Material.PAPER, "Info", NamedTextColor.WHITE,
            "Players online with the mod: ${plugin.withMod().size}",
            if (worlds.isEmpty()) "No worlds have their own rules" else "Own rules: ${worlds.joinToString(", ")}"))
    }

    private fun item(icon: Material, name: String, colour: NamedTextColor, vararg lines: String): ItemStack {
        val item = ItemStack(icon)
        item.editMeta { meta ->
            meta.displayName(plain(name, colour))
            meta.lore(lines.map { plain(it, NamedTextColor.GRAY) })
        }
        return item
    }

    private fun plain(text: String, colour: NamedTextColor): Component =
        Component.text(text, colour).decoration(TextDecoration.ITALIC, false)

    fun click(slot: Int) {
        // they could lose the permission while it's open
        if (!viewer.hasPermission("playermap.admin")) return viewer.closeInventory()
        val choice = choices.find { it.slot == slot } ?: return
        plugin.set(choice.rule, !allowed(choice))
        fill()
    }
}

/** Stops items being taken out of the menu and passes clicks on. */
internal class MenuListener : Listener {

    @EventHandler
    fun onClick(event: InventoryClickEvent) {
        val menu = event.inventory.getHolder(false) as? MapMenu ?: return
        event.isCancelled = true
        if (event.rawSlot in 0 until event.inventory.size) menu.click(event.rawSlot)
    }

    @EventHandler
    fun onDrag(event: InventoryDragEvent) {
        if (event.inventory.getHolder(false) is MapMenu) event.isCancelled = true
    }
}
