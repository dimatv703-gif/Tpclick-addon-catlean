package dev.dimatv703.clicktp

import net.minecraft.client.Minecraft
import net.minecraft.world.entity.player.Player
import su.catlean.api.addon.feature.AddonModule
import su.catlean.api.event.events.player.PlayerUpdateEvent
import su.catlean.gofra.Flow

object EbatteSratteModule : AddonModule("ebatte-sratte", "misc", listOf("ebatte", "hitmessage")) {
    private var delaySeconds by setting("Delay", 5, 1..30)
    private var serverMode by setting("Server", ChatMode.FUNNY_GAME)
    private var messageMode by setting("Mode", MessageMode.DEFAULT)
    private var customMessage by setting("CustomMessage", "Хорошая игра!")

    private val defaultMessages = listOf(
        "Хороший бой!",
        "Неплохо сыграно!",
        "Увидимся в следующем раунде!",
        "GG!"
    )

    private var lastAttackStrength = -1.0f
    private var lastMessageAt = 0L

    override fun onDisable() {
        lastAttackStrength = -1.0f
        lastMessageAt = 0L
    }

    @Flow
    private fun onPlayerUpdate(event: PlayerUpdateEvent) {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        if (mc.level == null) return

        val currentStrength = player.getAttackStrengthScale(0.0f)
        val attacked = lastAttackStrength >= 0.0f && currentStrength + 0.001f < lastAttackStrength
        lastAttackStrength = currentStrength

        val target = mc.crosshairPickEntity as? Player
        if (!attacked || target == null) return

        val now = System.currentTimeMillis()
        if (now - lastMessageAt < delaySeconds * 1000L) return

        val text = if (messageMode == MessageMode.DEFAULT) {
            defaultMessages.random()
        } else {
            customMessage.trim().take(200)
        }
        if (text.isEmpty()) return

        val body = "${target.name.string} $text"
        when (serverMode) {
            ChatMode.FUNNY_GAME -> player.connection.sendChat("!$body")
            ChatMode.OLD_SERVER -> player.connection.sendChat(">$body")
            ChatMode.LOCAL -> player.connection.sendChat(body)
            ChatMode.DIRECT_MESSAGE -> player.connection.sendCommand("msg ${target.name.string} $text")
        }
        lastMessageAt = now
    }

    private enum class ChatMode {
        FUNNY_GAME,
        OLD_SERVER,
        DIRECT_MESSAGE,
        LOCAL
    }

    private enum class MessageMode {
        DEFAULT,
        CUSTOM
    }
}
