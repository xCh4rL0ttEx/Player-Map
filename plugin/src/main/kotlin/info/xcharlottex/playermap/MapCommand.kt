package info.xcharlottex.playermap

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.command.TabExecutor
import org.bukkit.entity.Player

/** /playermap, with who and reload. */
internal class MapCommand(private val plugin: PlayerMap) : TabExecutor {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        when (args.firstOrNull()?.lowercase()) {
            null -> if (sender is Player) MapMenu(plugin, sender).open() else say(sender, "Use /$label who or /$label reload here.")
            "who" -> {
                val names = plugin.withMod().map { it.name }.sorted()
                say(sender, if (names.isEmpty()) "Nobody online has the mod." else "With the mod (${names.size}): ${names.joinToString(", ")}")
            }
            "reload" -> {
                plugin.reload()
                say(sender, "Config reloaded.")
            }
            else -> return false
        }
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, label: String, args: Array<out String>): List<String> =
        if (args.size == 1) listOf("who", "reload").filter { it.startsWith(args[0].lowercase()) } else emptyList()

    private fun say(to: CommandSender, text: String) = to.sendMessage(Component.text(text, NamedTextColor.GRAY))
}
