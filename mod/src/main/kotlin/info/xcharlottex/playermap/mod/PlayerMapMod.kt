package info.xcharlottex.playermap.mod

import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.fabricmc.fabric.api.event.player.UseBlockCallback
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.resources.Identifier
import net.minecraft.world.InteractionResult

class PlayerMapMod : ClientModInitializer {

    private val config = MapConfig.load()
    private val scanner = MapScanner()
    private val renderer = MapRenderer()
    private val beds = Beds(config)
    private val marks = Marks()
    private var rules = ServerRules.ALL
    private var level: ClientLevel? = null
    private val keys = mutableListOf<Pair<KeyMapping, () -> Unit>>()

    override fun onInitializeClient() {
        val category = KeyMapping.Category.register(id("main"))
        fun key(name: String, key: Int, action: () -> Unit) {
            val mapping = KeyMapping("key.playermap.$name", InputConstants.Type.KEYBOARD, key, category)
            keys += KeyMappingHelper.registerKeyMapping(mapping) to action
        }
        key("toggle", InputConstants.KEY_M) {
            config.enabled = !config.enabled
            config.save()
        }
        key("zoom_in", InputConstants.KEY_EQUALS) { zoom(-1) }
        key("zoom_out", InputConstants.KEY_MINUS) { zoom(1) }
        key("move", InputConstants.KEY_B) {
            config.corner = (config.corner + 1) % 4
            config.save()
        }
        key("rotate", InputConstants.KEY_N) {
            config.rotate = !config.rotate
            done(if (config.rotate) "Turns with you" else "North is up")
        }
        key("radar", InputConstants.KEY_H) { radar() }
        key("caves", InputConstants.KEY_V) {
            config.caves = !config.caves
            done(if (!rules.caves()) "Caves are off here" else if (config.caves) "Caves on" else "Caves off")
        }
        key("colour", InputConstants.KEY_J) {
            val next = ArrowColour.after(config.arrowColour)
            config.arrowColour = next.hex
            done("${next.label} arrow")
        }
        key("compass", InputConstants.KEY_U) { compass() }
        key("clock", InputConstants.KEY_I) {
            config.clock = !config.clock
            done(if (!rules.clock()) "The clock is off here" else if (config.clock) "Clock on" else "Clock off")
        }

        key("marks", InputConstants.KEY_R) { marks() }

        PayloadTypeRegistry.clientboundPlay().register(ServerRules.TYPE, ServerRules.CODEC)
        ClientPlayNetworking.registerGlobalReceiver(ServerRules.TYPE) { sent, _ -> rules = sent }
        PayloadTypeRegistry.clientboundPlay().register(BedMessage.TYPE, BedMessage.CODEC)
        ClientPlayNetworking.registerGlobalReceiver(BedMessage.TYPE) { sent, _ -> beds.sent(BedSpot.read(sent.data())) }
        PayloadTypeRegistry.clientboundPlay().register(HomesMessage.TYPE, HomesMessage.CODEC)
        ClientPlayNetworking.registerGlobalReceiver(HomesMessage.TYPE) { sent, _ -> marks.sent(HomeSpot.read(sent.data())) }
        marks.share()
        ClientPlayConnectionEvents.DISCONNECT.register { _, client ->
            client.execute {
                rules = ServerRules.ALL
                beds.left()
                marks.left()
            }
        }
        UseBlockCallback.EVENT.register { _, world, _, hit ->
            if (world.isClientSide()) beds.clicked(world, hit.blockPos)
            InteractionResult.PASS
        }
        ClientReceiveMessageEvents.GAME.register { message, _ -> beds.heard(Minecraft.getInstance(), message) }

        ClientTickEvents.END_CLIENT_TICK.register { mc -> tick(mc) }
        HudElementRegistry.addLast(id("minimap")) { graphics, delta ->
            val mc = Minecraft.getInstance()
            if (config.enabled && rules.map() && mc.player != null && mc.level != null) {
                val home = if (config.compass == MapConfig.BED && rules.compass()) beds.find(mc) else null
                val shown = marks.shown(config, rules, mc.level!!.dimension().identifier().toString())
                renderer.draw(graphics, mc, config, rules, scanner, home, shown, delta.getGameTimeDeltaPartialTick(false))
            }
        }
    }

    private fun tick(mc: Minecraft) {
        for ((key, action) in keys) while (key.consumeClick()) action()
        // new world or dimension, so start the map again
        if (mc.level !== level) {
            level = mc.level
            scanner.clear()
            renderer.clear()
        }
        val world = mc.level ?: return
        val player = mc.player ?: return
        if (config.enabled && rules.map()) scanner.tick(world, player, config.caves && rules.caves())
    }

    private fun zoom(by: Int) {
        config.zoom = (config.zoom + by).coerceIn(MapConfig.ZOOMS.indices)
        done("${config.blocks()} blocks")
    }

    // world spawn, then your bed, then off
    private fun compass() {
        val next = MapConfig.COMPASS.indexOf(config.compass) + 1
        config.compass = MapConfig.COMPASS[next % MapConfig.COMPASS.size]
        done(when {
            !rules.compass() -> "The compass is off here"
            config.compass == MapConfig.SPAWN -> "To world spawn"
            config.compass == MapConfig.OFF -> "Compass off"
            beds.find(Minecraft.getInstance()) == null -> "No bed yet"
            else -> "To your bed"
        })
    }

    // both, then only players, then nothing
    private fun radar() {
        if (config.players && config.mobs) {
            config.mobs = false
        } else if (config.players) {
            config.players = false
        } else {
            config.players = true
            config.mobs = true
        }
        done(when {
            !rules.players() && !rules.mobs() -> "Off on this server"
            config.mobs -> "Players and mobs"
            config.players -> "Players only"
            else -> "Players and mobs off"
        })
    }

    // both, then only waypoints, then only homes, then nothing
    private fun marks() {
        if (config.homes && config.waypoints) {
            config.homes = false
        } else if (config.waypoints) {
            config.waypoints = false
            config.homes = true
        } else if (config.homes) {
            config.homes = false
        } else {
            config.homes = true
            config.waypoints = true
        }
        done(when {
            !rules.homes() && !rules.waypoints() -> "Off on this server"
            config.homes && config.waypoints -> "Homes and waypoints"
            config.waypoints -> "Waypoints only"
            config.homes -> "Homes only"
            else -> "Homes and waypoints off"
        })
    }

    private fun done(text: String) {
        renderer.say(text)
        config.save()
    }

    companion object {
        @JvmStatic
        fun id(path: String): Identifier = Identifier.fromNamespaceAndPath("playermap", path)
    }
}
