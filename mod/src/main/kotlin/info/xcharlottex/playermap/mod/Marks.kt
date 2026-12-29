package info.xcharlottex.playermap.mod

import net.fabricmc.loader.api.FabricLoader
import java.util.function.Supplier

/** Something to show on the map. Homes don't have a letter, they get a little house. */
internal class Mark(val letter: String?, val colour: Int, val dimension: String, val x: Double, val z: Double)

/** Your homes from the plugin, and waypoints from the Player Waypoints mod. */
internal class Marks {

    private companion object {
        const val HOMES = "playermap:homes"
        const val WAYPOINTS = "playerwaypoints:marks"
        const val HOME_COLOUR = 0xFFFFA63D.toInt()
    }

    private var homes = emptyList<HomeSpot>()

    /** Lets Player Waypoints show your homes too. Neither mod needs the other. */
    fun share() {
        FabricLoader.getInstance().objectShare.put(HOMES, Supplier<List<Map<String, Any>>> {
            homes.map { mapOf("name" to it.name(), "dimension" to it.dimension(), "x" to it.x(), "y" to it.y(), "z" to it.z()) }
        })
    }

    fun sent(spots: List<HomeSpot>) {
        homes = spots
    }

    fun left() {
        homes = emptyList()
    }

    /** Everything to show in this dimension. */
    fun shown(c: MapConfig, rules: ServerRules, dimension: String): List<Mark> {
        val all = mutableListOf<Mark>()
        if (c.homes && rules.homes()) {
            homes.mapTo(all) { Mark(null, HOME_COLOUR, it.dimension(), it.x() + 0.5, it.z() + 0.5) }
        }
        if (c.waypoints && rules.waypoints()) waypoints().mapNotNullTo(all) { read(it) }
        return all.filter { it.dimension == dimension }
    }

    private fun waypoints(): List<*> =
        (FabricLoader.getInstance().objectShare.get(WAYPOINTS) as? Supplier<*>)?.get() as? List<*> ?: emptyList<Any>()

    // from another mod, so nothing about it is certain
    private fun read(waypoint: Any?): Mark? {
        val w = waypoint as? Map<*, *> ?: return null
        val x = (w["x"] as? Number)?.toDouble() ?: return null
        val z = (w["z"] as? Number)?.toDouble() ?: return null
        val colour = (w["colour"] as? Number)?.toInt() ?: 0xFFFFFF
        return Mark((w["letter"] as? String)?.take(1) ?: "?", colour or 0xFF000000.toInt(), w["dimension"] as? String ?: return null, x + 0.5, z + 0.5)
    }
}
