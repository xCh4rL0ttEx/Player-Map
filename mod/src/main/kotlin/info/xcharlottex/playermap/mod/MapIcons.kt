package info.xcharlottex.playermap.mod

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.core.GlobalPos
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.LodestoneTracker
import java.util.Optional

/** The compass and clock beside the map. They're the game's own items. */
internal class MapIcons {

    private companion object {
        const val SIZE = 16
        const val GAP = 3
    }

    private val clock by lazy { ItemStack(Items.CLOCK) }
    private val toSpawn by lazy { ItemStack(Items.COMPASS) }
    private var toBed: ItemStack? = null
    private var bed: GlobalPos? = null

    /** One above the other from the top of the map, on the side facing the middle of the screen. */
    fun draw(g: GuiGraphicsExtractor, left: Int, top: Int, full: Int, right: Boolean, c: MapConfig, rules: ServerRules, home: GlobalPos?) {
        val x = if (right) left - GAP - SIZE else left + full + GAP
        var y = top
        if (rules.compass() && c.compass != MapConfig.OFF) {
            g.item(if (c.compass == MapConfig.BED) bedCompass(home) else toSpawn, x, y)
            y += SIZE + GAP
        }
        if (rules.clock() && c.clock) g.item(clock, x, y)
    }

    // a compass can point at any block, and spins when it has nowhere to point
    private fun bedCompass(home: GlobalPos?): ItemStack {
        toBed?.let { if (bed == home) return it }
        val made = ItemStack(Items.COMPASS)
        made.set(DataComponents.LODESTONE_TRACKER, LodestoneTracker(Optional.ofNullable(home), false))
        made.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false)
        toBed = made
        bed = home
        return made
    }
}
