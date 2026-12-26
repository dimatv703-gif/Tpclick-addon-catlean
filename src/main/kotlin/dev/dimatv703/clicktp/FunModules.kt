package dev.dimatv703.clicktp

import net.minecraft.client.Minecraft
import net.minecraft.world.entity.player.PlayerModelPart
import su.catlean.api.addon.feature.AddonModule
import su.catlean.api.event.events.player.PlayerUpdateEvent
import su.catlean.gofra.Flow
import kotlin.random.Random

object TwerkModule : AddonModule("twerk", "fun", listOf("dance")) {
    private var delay by setting("Delay", 2, 1..20)

    private var ticks = 0
    private var previousSneakState = false

    override fun onEnable() {
        val mc = Minecraft.getInstance()
        previousSneakState = mc.options.keyShift.isDown
        ticks = 0
    }

    override fun onDisable() {
        Minecraft.getInstance().options.keyShift.setDown(previousSneakState)
        ticks = 0
    }

    @Flow
    private fun onPlayerUpdate(event: PlayerUpdateEvent) {
        val mc = Minecraft.getInstance()
        if (mc.player == null || mc.level == null) return

        ticks++
        val sneak = (ticks / delay) % 2 == 0
        mc.options.keyShift.setDown(sneak)
    }
}

object SkinDerpModule : AddonModule("skin-derp", "fun", listOf("skinderp")) {
    private var delay by setting("Delay", 2, 0..20)
    private var sync by setting("Sync", false)

    private var ticks = 0
    private var previousParts: Set<PlayerModelPart> = emptySet()

    override fun onEnable() {
        val mc = Minecraft.getInstance()
        previousParts = mc.options.modelParts.toSet()
        ticks = 0
    }

    override fun onDisable() {
        val options = Minecraft.getInstance().options
        PlayerModelPart.values().forEach { part ->
            options.setModelPart(part, part in previousParts)
        }
        ticks = 0
    }

    @Flow
    private fun onPlayerUpdate(event: PlayerUpdateEvent) {
        val mc = Minecraft.getInstance()
        if (mc.player == null || mc.level == null) return

        ticks++
        val interval = delay.coerceAtLeast(1)
        if (ticks % interval != 0) return

        val parts = PlayerModelPart.values()
        if (sync) {
            val enabled = parts.any { mc.options.isModelPartEnabled(it) }
            parts.forEach { mc.options.setModelPart(it, !enabled) }
        } else {
            parts.forEach { part ->
                mc.options.setModelPart(part, Random.nextBoolean())
            }
        }
    }
}
