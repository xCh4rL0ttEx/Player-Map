package info.xcharlottex.playermap.mod

import com.google.gson.GsonBuilder
import net.fabricmc.loader.api.FabricLoader
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

/** Saved in config/player-map.json */
internal class MapConfig {

    var enabled = true
    // 0 top left, 1 top right, 2 bottom right, 3 bottom left
    var corner = 0
    var size = 90
    var zoom = 2
    var rotate = true
    var showCoords = true
    /** What the compass points to: spawn, bed or off. */
    var compass = SPAWN
    var clock = true
    var players = true
    var mobs = true
    var caves = true
    var homes = true
    var waypoints = true
    /** Your own arrow, any hex colour. */
    var arrowColour = ArrowColour.WHITE.hex
    /** Your bed on each server, so the compass can find it. */
    var beds = mutableMapOf<String, String>()

    /** Blocks across the map right now. */
    fun blocks() = ZOOMS[zoom]

    fun save() {
        try {
            Files.writeString(file(), GSON.toJson(this))
        } catch (ignored: IOException) {
        }
    }

    // keeps hand-edited values sensible
    private fun tidy(): MapConfig {
        corner = corner.coerceIn(0, 3)
        size = size.coerceIn(60, 160)
        zoom = zoom.coerceIn(ZOOMS.indices)
        if (compass !in COMPASS) compass = SPAWN
        return this
    }

    companion object {
        /** Blocks across the map at each zoom level. */
        val ZOOMS = intArrayOf(32, 48, 64, 96, 128)

        const val SPAWN = "spawn"
        const val BED = "bed"
        const val OFF = "off"
        val COMPASS = listOf(SPAWN, BED, OFF)

        private val GSON = GsonBuilder().setPrettyPrinting().create()

        private fun file(): Path = FabricLoader.getInstance().configDir.resolve("player-map.json")

        fun load(): MapConfig {
            try {
                val file = file()
                if (Files.exists(file)) {
                    val config: MapConfig? = GSON.fromJson(Files.readString(file), MapConfig::class.java)
                    if (config != null) return config.tidy()
                }
            } catch (ignored: Exception) {
                // a broken file just goes back to the defaults
            }
            return MapConfig().also { it.save() }
        }
    }
}
