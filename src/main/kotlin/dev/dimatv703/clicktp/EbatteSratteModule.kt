package dev.dimatv703.clicktp

import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import net.minecraft.world.entity.player.Player
import su.catlean.api.addon.feature.AddonModule
import su.catlean.api.event.events.player.PlayerUpdateEvent
import su.catlean.gofra.Flow
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readLines
import kotlin.io.path.writeText

object EbatteSratteModule : AddonModule("ebatte-sratte", "misc", listOf("ebatte", "hitmessage")) {
    private var delaySeconds by setting("Delay", 5, 1..30)
    private var serverMode by setting("Server", ChatMode.FUNNY_GAME)

    private var lastAttackStrength = -1.0f
    private var pendingTarget: Player? = null
    private var pendingHurtTime = 0
    private var pendingTicks = 0
    private var lastMessageAt = 0L

    private val messageFile: Path
        get() = FabricLoader.getInstance().configDir
            .resolve("clicktp-catlean")
            .resolve("ebattesratte.txt")

    override fun onDisable() {
        lastAttackStrength = -1.0f
        pendingTarget = null
        pendingTicks = 0
        lastMessageAt = 0L
    }

    @Flow
    private fun onPlayerUpdate(event: PlayerUpdateEvent) {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        if (mc.level == null) return

        // A drop in attack strength only marks an attack attempt; it never sends a message by itself.
        val currentStrength = player.getAttackStrengthScale(0.0f)
        if (lastAttackStrength >= 0.0f && currentStrength + 0.001f < lastAttackStrength) {
            val target = mc.crosshairPickEntity as? Player
            if (target != null) {
                pendingTarget = target
                pendingHurtTime = target.hurtTime
                pendingTicks = 8
            }
        }
        lastAttackStrength = currentStrength

        val target = pendingTarget ?: return
        pendingTicks--
        // Only a server-confirmed hurt-time increase counts as a successful hit.
        if (target.isRemoved || target.hurtTime <= pendingHurtTime) {
            if (pendingTicks <= 0 || target.isRemoved) pendingTarget = null
            return
        }

        pendingTarget = null
        if (System.currentTimeMillis() - lastMessageAt < delaySeconds * 1000L) return

        val line = loadMessages().randomOrNull() ?: return
        val message = line.replace("{player}", target.name.string).trim().take(200)
        if (message.isEmpty()) return

        when (serverMode) {
            ChatMode.FUNNY_GAME -> player.connection.sendChat("!$message")
            ChatMode.OLD_SERVER -> player.connection.sendChat(">$message")
            ChatMode.LOCAL -> player.connection.sendChat(message)
            ChatMode.DIRECT_MESSAGE -> player.connection.sendCommand("msg ${target.name.string} $message")
        }
        lastMessageAt = System.currentTimeMillis()
    }

    private fun loadMessages(): List<String> {
        return try {
            Files.createDirectories(messageFile.parent)
            if (!messageFile.exists()) {
                messageFile.writeText(
                    "# Одна строка = один вариант сообщения. Можно использовать {player} для ника цели.\n" +
                    "{player}, хорошая игра!\n" +
                    "GG, {player}!\n"
                )
            }
            messageFile.readLines()
                .map(String::trim)
                .filter { it.isNotEmpty() && !it.startsWith("#") }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private enum class ChatMode {
        FUNNY_GAME,
        OLD_SERVER,
        DIRECT_MESSAGE,
        LOCAL
    }
}
