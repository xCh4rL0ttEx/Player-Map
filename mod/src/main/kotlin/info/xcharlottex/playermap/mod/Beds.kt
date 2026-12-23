package info.xcharlottex.playermap.mod

import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.core.GlobalPos
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.TranslatableContents
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.BedBlock
import net.minecraft.world.level.block.RespawnAnchorBlock

/**
 * Finds your bed. Single player worlds know it and the plugin sends it.
 * On other servers it's remembered when you set your spawn.
 */
internal class Beds(private val config: MapConfig) {

    private var told = false
    private var sent: BedSpot? = null
    private var used: BedSpot? = null
    private var usedAt = 0L

    /** From the plugin, null when you don't have a bed. */
    fun sent(spot: BedSpot?) {
        told = true
        sent = spot
    }

    fun left() {
        told = false
        sent = null
        used = null
    }

    /** You clicked a bed or a respawn anchor. */
    fun clicked(level: Level, pos: BlockPos) {
        if (!isBed(level, pos)) return
        used = BedSpot(level.dimension().identifier().toString(), pos.x, pos.y, pos.z)
        usedAt = System.currentTimeMillis()
    }

    /** The game says "Respawn point set" when it worked. */
    fun heard(mc: Minecraft, message: Component) {
        val contents = message.contents
        if (contents !is TranslatableContents || contents.key != "block.minecraft.set_spawn") return
        val spot = used ?: return
        val server = mc.currentServer?.ip ?: return
        if (System.currentTimeMillis() - usedAt > 5000) return
        config.beds[server] = spot.text()
        config.save()
    }

    fun find(mc: Minecraft): GlobalPos? {
        val world = mc.singleplayerServer
        if (world != null) {
            val me = mc.player ?: return null
            val spawn = world.playerList.getPlayer(me.uuid)?.respawnConfig?.respawnData() ?: return null
            return GlobalPos.of(spawn.dimension(), spawn.pos())
        }
        if (told) return sent?.let { place(it) }
        val server = mc.currentServer?.ip ?: return null
        val spot = place(BedSpot.parse(config.beds[server]) ?: return null) ?: return null
        val level = mc.level
        // it's been broken, so forget it
        if (level != null && level.dimension() == spot.dimension() && level.isLoaded(spot.pos()) && !isBed(level, spot.pos())) {
            config.beds.remove(server)
            config.save()
            return null
        }
        return spot
    }

    private fun isBed(level: Level, pos: BlockPos): Boolean {
        val block = level.getBlockState(pos).block
        return block is BedBlock || block is RespawnAnchorBlock
    }

    private fun place(spot: BedSpot): GlobalPos? {
        val dimension = Identifier.tryParse(spot.dimension()) ?: return null
        return GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension), BlockPos(spot.x(), spot.y(), spot.z()))
    }
}
