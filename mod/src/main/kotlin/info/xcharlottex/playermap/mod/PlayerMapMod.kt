package info.xcharlottex.playermap.mod

import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.resources.Identifier

class PlayerMapMod : ClientModInitializer {

    private val config = MapConfig.load()
    private val scanner = MapScanner()
    private val renderer = MapRenderer()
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

        PayloadTypeRegistry.clientboundPlay().register(ServerRules.TYPE, ServerRules.CODEC)
        ClientPlayNetworking.registerGlobalReceiver(ServerRules.TYPE) { sent, _ -> rules = sent }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client -> client.execute { rules = ServerRules.ALL } }

        ClientTickEvents.END_CLIENT_TICK.register { mc -> tick(mc) }
        HudElementRegistry.addLast(id("minimap")) { graphics, delta ->
            val mc = Minecraft.getInstance()
            if (config.enabled && rules.map() && mc.player != null && mc.level != null) {
                renderer.draw(graphics, mc, config, rules, scanner, delta.getGameTimeDeltaPartialTick(false))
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

    private fun done(text: String) {
        renderer.say(text)
        config.save()
    }

    companion object {
        @JvmStatic
        fun id(path: String): Identifier = Identifier.fromNamespaceAndPath("playermap", path)
    }
}
