package info.xcharlottex.playermap.mod

import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.core.GlobalPos
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.LodestoneTracker
import java.util.Optional

/** The coordinates, compass and clock under the map. The icons are the game's own items. */
internal class UnderMap {

    private companion object {
        const val ICON = 16
        const val GAP = 2
        const val LINE = 10
        const val WHITE = 0xFFFFFFFF.toInt()
    }

    private val clock by lazy { ItemStack(Items.CLOCK) }
    private val toSpawn by lazy { ItemStack(Items.COMPASS) }
    private var toBed: ItemStack? = null
    private var bed: GlobalPos? = null

    private var coords = listOf<String>()
    private var icons = listOf<ItemStack>()
    private var rows = 0

    /** Works out what to show and says how tall it is. */
    fun plan(font: Font, full: Int, x: Int, y: Int, z: Int, c: MapConfig, rules: ServerRules, home: GlobalPos?): Int {
        icons = buildList {
            if (rules.compass() && c.compass == MapConfig.SPAWN) add(toSpawn)
            if (rules.compass() && c.compass == MapConfig.BED) add(bedCompass(home))
            if (rules.clock() && c.clock) add(clock)
        }
        if (!c.showCoords) {
            coords = emptyList()
            return if (icons.isEmpty()) 0 else ICON + GAP
        }
        val whole = "$x, $y, $z"
        coords = listOf(whole)
        if (icons.isEmpty()) return LINE
        val split = listOf("$x, $y,", "$z")
        rows = MapMath.coordRows(font.width(whole), split.maxOf { font.width(it) }, full - iconsWide() - 3)
        if (rows == 2) coords = split
        return ICON + GAP + if (rows == 0) LINE else 0
    }

    fun draw(g: GuiGraphicsExtractor, font: Font, left: Int, y: Int, full: Int, centred: (String, Int) -> Unit) {
        if (icons.isEmpty()) {
            coords.forEach { centred(it, y) }
            return
        }
        // nothing beside them, so the icons go in the middle
        val alone = coords.isEmpty() || rows == 0
        var x = if (alone) left + (full - iconsWide()) / 2 else left + full - iconsWide()
        for (icon in icons) {
            g.item(icon, x, y)
            x += ICON + GAP
        }
        when {
            coords.isEmpty() -> return
            rows == 0 -> centred(coords[0], y + ICON + GAP)
            rows == 1 -> g.text(font, coords[0], left + 1, y + 4, WHITE, true)
            else -> coords.forEachIndexed { i, line -> g.text(font, line, left + 1, y + i * 9, WHITE, true) }
        }
    }

    private fun iconsWide() = icons.size * ICON + (icons.size - 1) * GAP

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
