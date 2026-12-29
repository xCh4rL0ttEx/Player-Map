package info.xcharlottex.playermap.mod

import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.player.LocalPlayer
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.renderer.texture.DynamicTexture
import net.minecraft.core.GlobalPos
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.MobCategory
import net.minecraft.world.entity.decoration.ArmorStand
import net.minecraft.world.entity.monster.Enemy
import net.minecraft.world.entity.player.Player
import net.minecraft.world.phys.Vec3
import java.util.function.Supplier
import kotlin.math.abs
import kotlin.math.roundToInt

/** Draws the map, the players and mobs on it and the text under it. */
internal class MapRenderer {

    private companion object {
        val TEXTURE = PlayerMapMod.id("minimap")
        const val MARGIN = 6
        const val BORDER = 2
        const val WHITE = 0xFFFFFFFF.toInt()
        const val BLACK = 0xFF000000.toInt()
        const val HOSTILE = 0xFFFF3B3B.toInt()
        const val FRIENDLY = 0xFFFFD83D.toInt()
        const val WATER = 0xFF00E5FF.toInt()
        const val BOSS = 0xFFD62BFF.toInt()
        const val NORTH = 0xFFFF5555.toInt()
        const val FRAME = 0xFF2B2B2B.toInt()
        const val EMPTY = 0xFF101010.toInt()
        // mobs far above or below you are left out
        const val MOB_HEIGHT = 16
        // these fly, so they show at any height
        val FLYING_BOSSES = setOf("ender_dragon", "wither")
        val BOSSES = FLYING_BOSSES + setOf("elder_guardian", "warden")
        val WATER_MOBS = setOf(MobCategory.WATER_CREATURE, MobCategory.UNDERGROUND_WATER_CREATURE,
            MobCategory.WATER_AMBIENT, MobCategory.AXOLOTLS)
        const val SIZE = MapTiles.SIZE
    }

    private val faces = MobFaces()
    private val icons = MapIcons()
    private var texture: DynamicTexture? = null
    private var uploaded: MapTiles? = null
    private var note = ""
    private var noteUntil = 0L

    /** Shows a short message under the map. */
    fun say(text: String) {
        note = text
        noteUntil = System.currentTimeMillis() + 2000
    }

    /** Mobs in another world can have the same ids. */
    fun clear() = faces.clear()

    private fun upload(mc: Minecraft, tiles: MapTiles) {
        val texture = texture ?: DynamicTexture(Supplier { "Player Map" }, NativeImage(SIZE, SIZE, true)).also {
            mc.textureManager.register(TEXTURE, it)
            texture = it
        }
        if (!tiles.takeChanged() && uploaded === tiles) return
        val image = texture.pixels ?: return
        uploaded = tiles
        for (y in 0 until SIZE) {
            for (x in 0 until SIZE) image.setPixel(x, y, tiles.pixels[y * SIZE + x])
        }
        texture.upload()
    }

    fun draw(g: GuiGraphicsExtractor, mc: Minecraft, c: MapConfig, rules: ServerRules, scanner: MapScanner,
             home: GlobalPos?, marks: List<Mark>, partial: Float) {
        val player: LocalPlayer = mc.player ?: return
        val tiles = scanner.shown()
        upload(mc, tiles)

        val noteShown = System.currentTimeMillis() < noteUntil
        val full = c.size + BORDER * 2
        val lines = (if (c.showCoords) 1 else 0) + (if (noteShown) 1 else 0)
        val right = c.corner == 1 || c.corner == 2
        val left = if (right) g.guiWidth() - MARGIN - full else MARGIN
        val top = if (c.corner >= 2) g.guiHeight() - MARGIN - full - lines * 10 else MARGIN

        g.fill(left, top, left + full, top + full, FRAME)
        val x = left + BORDER
        val y = top + BORDER
        g.fill(x, y, x + c.size, y + c.size, EMPTY)

        val at = player.getPosition(partial)
        val facing = MapMath.facing(player.getViewYRot(partial))
        val turn = if (c.rotate) -facing else 0f
        val scale = c.size / c.blocks().toFloat()
        val half = c.size / 2f

        g.enableScissor(x, y, x + c.size, y + c.size)
        g.pose().pushMatrix()
        g.pose().translate(x + half, y + half)
        g.pose().rotate(turn)
        g.pose().scale(scale, scale)
        g.pose().translate((tiles.originX - at.x).toFloat(), (tiles.originZ - at.z).toFloat())
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, 0, 0, 0f, 0f, SIZE, SIZE, SIZE, SIZE)
        g.pose().popMatrix()
        dots(g, mc, c, rules, at, partial, x + half, y + half, turn, scale)
        g.disableScissor()
        for (mark in marks) mark(g, mc.font, mark, at, x + half, y + half, half, turn, scale)

        arrow(g, x + half, y + half, if (c.rotate) 0f else facing, ArrowColour.read(c.arrowColour))
        compass(g, mc.font, x + half, y + half, half, turn)

        icons.draw(g, left, top, full, right, c, rules, home)

        var textY = top + full + 2
        if (c.showCoords) {
            text(g, mc.font, "${player.blockX}, ${player.blockY}, ${player.blockZ}", textY, left, full, right)
            textY += 10
        }
        if (noteShown) text(g, mc.font, note, textY, left, full, right)
    }

    // centred under the map, but never off the side of the screen
    private fun text(g: GuiGraphicsExtractor, font: Font, text: String, y: Int, left: Int, full: Int, right: Boolean) {
        val w = font.width(text)
        val x = when {
            w <= full -> left + (full - w) / 2
            right -> left + full - w
            else -> left
        }
        g.text(font, text, x, y, WHITE, true)
    }

    private fun dots(g: GuiGraphicsExtractor, mc: Minecraft, c: MapConfig, rules: ServerRules, at: Vec3, partial: Float,
                     middleX: Float, middleY: Float, turn: Float, scale: Float) {
        val players = c.players && rules.players()
        val mobs = c.mobs && rules.mobs()
        if (!players && !mobs) return
        val level = mc.level ?: return
        faces.newFrame()
        // players go on top of mobs
        val shown = level.entitiesForRendering().filterIsInstance<LivingEntity>().sortedBy { it is Player }
        for (entity in shown) {
            if (entity === mc.player || entity is ArmorStand) continue
            // sneaking and invisible players stay hidden, like their name tags
            if (entity.isInvisible || entity.isSpectator) continue
            val person = entity is Player
            if (person && (!players || entity.isCrouching)) continue
            val name = if (person) "" else BuiltInRegistries.ENTITY_TYPE.getKey(entity.type).path
            if (!person && (!mobs || (abs(entity.y - at.y) > MOB_HEIGHT && name !in FLYING_BOSSES))) continue

            val there = entity.getPosition(partial)
            val p = MapMath.turn((there.x - at.x).toFloat() * scale, (there.z - at.z).toFloat() * scale, turn)
            val px = (middleX + p[0]).roundToInt()
            val py = (middleY + p[1]).roundToInt()
            // off the map, so don't make a face for it
            if (abs(px - middleX) > c.size / 2f + 8 || abs(py - middleY) > c.size / 2f + 8) continue
            val boss = name in BOSSES
            val colour = when {
                person -> WHITE
                boss -> BOSS
                entity is Enemy -> HOSTILE
                name == "turtle" || entity.type.category in WATER_MOBS -> WATER
                else -> FRIENDLY
            }
            val face = if (person) null else faces.get(mc, entity)
            // bosses are bigger so they stand out
            if (face != null) {
                drawFace(g, face, px, py, if (boss) 0.75f else 0.5f, colour)
            } else {
                val r = if (person || boss) 2 else 1
                g.fill(px - r - 1, py - r - 1, px + r + 1, py + r + 1, BLACK)
                g.fill(px - r, py - r, px + r, py + r, colour)
            }
        }
    }

    // ones too far away sit on the edge, so you know which way to go
    private fun mark(g: GuiGraphicsExtractor, font: Font, mark: Mark, at: Vec3, middleX: Float, middleY: Float,
                     half: Float, turn: Float, scale: Float) {
        val p = MapMath.keepIn(MapMath.turn((mark.x - at.x).toFloat() * scale, (mark.z - at.z).toFloat() * scale, turn), half - 5)
        val x = (middleX + p[0]).roundToInt()
        val y = (middleY + p[1]).roundToInt()
        if (mark.letter == null) return house(g, x, y, mark.colour)
        g.fill(x - 5, y - 5, x + 5, y + 5, BLACK)
        g.fill(x - 4, y - 4, x + 4, y + 4, mark.colour)
        g.text(font, mark.letter, x - font.width(mark.letter) / 2, y - 4, MapMath.textOn(mark.colour), false)
    }

    private fun house(g: GuiGraphicsExtractor, x: Int, y: Int, colour: Int) {
        for (row in 0..4) g.fill(x - row - 1, y - 5 + row, x + row + 1, y - 4 + row, BLACK)
        g.fill(x - 4, y, x + 4, y + 5, BLACK)
        for (row in 0..2) g.fill(x - row - 1, y - 3 + row, x + row + 1, y - 2 + row, colour)
        g.fill(x - 3, y, x + 3, y + 4, WHITE)
        g.fill(x - 1, y + 1, x + 1, y + 4, BLACK)
    }

    // the face with a coloured edge, so you can still tell what kind of mob it is
    private fun drawFace(g: GuiGraphicsExtractor, face: Identifier, x: Int, y: Int, scale: Float, colour: Int) {
        val size = FacePainter.SIZE
        val half = size / 2
        g.pose().pushMatrix()
        g.pose().translate(x.toFloat(), y.toFloat())
        g.pose().scale(scale, scale)
        g.fill(-half - 2, -half - 2, half + 2, half + 2, colour)
        g.fill(-half, -half, half, half, FRAME)
        g.blit(RenderPipelines.GUI_TEXTURED, face, -half, -half, 0f, 0f, size, size, size, size)
        g.pose().popMatrix()
    }

    private fun arrow(g: GuiGraphicsExtractor, x: Float, y: Float, angle: Float, colour: Int) {
        g.pose().pushMatrix()
        g.pose().translate(x, y)
        g.pose().rotate(angle)
        g.pose().scale(0.5f, 0.5f)
        for (row in 0 until 7) g.fill(-row - 1, row * 2 - 9, row + 1, row * 2 - 5, BLACK)
        for (row in 0 until 5) g.fill(-row - 1, row * 2 - 6, row + 1, row * 2 - 4, colour)
        g.pose().popMatrix()
    }

    private fun compass(g: GuiGraphicsExtractor, font: Font, x: Float, y: Float, half: Float, turn: Float) {
        letter(g, font, "N", 0f, -1f, x, y, half, turn, NORTH)
        letter(g, font, "E", 1f, 0f, x, y, half, turn, WHITE)
        letter(g, font, "S", 0f, 1f, x, y, half, turn, WHITE)
        letter(g, font, "W", -1f, 0f, x, y, half, turn, WHITE)
    }

    private fun letter(g: GuiGraphicsExtractor, font: Font, name: String, wayX: Float, wayY: Float,
                       x: Float, y: Float, half: Float, turn: Float, colour: Int) {
        val way = MapMath.turn(wayX, wayY, turn)
        val p = MapMath.edge(way[0], way[1], half - 5)
        g.text(font, name, (x + p[0] - font.width(name) / 2f).roundToInt(), (y + p[1] - 4).roundToInt(), colour, true)
    }
}
