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

    private var trackedTarget: Player? = null
    private var trackedHurtTime = 0
    private var trackedHealth = 0.0f
    private var lastMessageAt = 0L

    private val messageFile: Path
        get() = FabricLoader.getInstance().gameDir
            .resolve("CatleanAddons")
            .resolve("ebattesratte.txt")

    override fun onDisable() {
        trackedTarget = null
        trackedHurtTime = 0
        trackedHealth = 0.0f
        lastMessageAt = 0L
    }

    @Flow
    private fun onPlayerUpdate(event: PlayerUpdateEvent) {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        if (mc.level == null) {
            trackedTarget = null
            return
        }

        val target = mc.crosshairPickEntity as? Player
        if (target == null || target.isRemoved) {
            trackedTarget = null
            return
        }

        // Start tracking whenever a player enters the crosshair.
        if (trackedTarget !== target) {
            trackedTarget = target
            trackedHurtTime = target.hurtTime
            trackedHealth = target.health
            return
        }

        // Server-confirmed damage is visible as a health drop or a hurt-time reset.
        val wasHit = target.health + 0.001f < trackedHealth ||
            target.hurtTime > trackedHurtTime

        trackedHealth = target.health
        trackedHurtTime = target.hurtTime
        if (!wasHit) return

        val now = System.currentTimeMillis()
        if (now - lastMessageAt < delaySeconds * 1000L) return

        val line = loadMessages().randomOrNull() ?: return
        val message = "${target.name.string} $line".trim().take(200)
        if (message.isEmpty()) return

        when (serverMode) {
            ChatMode.FUNNY_GAME -> player.connection.sendChat("!$message")
            ChatMode.LOCAL -> player.connection.sendChat(message)
        }
        lastMessageAt = now
    }

    private fun loadMessages(): List<String> {
        return try {
            Files.createDirectories(messageFile.parent)
            if (!messageFile.exists()) {
                messageFile.writeText(
                    "# Одна строка = один вариант сообщения. Ник атакованного игрока автоматически добавляется в начало.\n" +
                    "хорошая игра!\n" +
                    "GG!\n"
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
        LOCAL
    }
}
