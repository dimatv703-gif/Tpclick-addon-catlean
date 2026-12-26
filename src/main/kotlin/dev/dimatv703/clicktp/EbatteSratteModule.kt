package dev.dimatv703.clicktp

import net.fabricmc.fabric.api.event.player.AttackEntityCallback
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.util.ActionResult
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

    private var pendingTarget: Player? = null
    private var pendingHealth = 0.0f
    private var pendingHurtTime = 0
    private var pendingTicks = 0
    private var lastMessageAt = 0L

    private val messageFile: Path
        get() = FabricLoader.getInstance().gameDir
            .resolve("CatleanAddons")
            .resolve("ebattesratte.txt")

    init {
        // Capture the exact entity passed to the vanilla attack action instead of relying on the crosshair.
        AttackEntityCallback.EVENT.register { player, world, hand, entity, hitResult ->
            if (player === Minecraft.getInstance().player && entity is Player) {
                pendingTarget = entity
                pendingHealth = entity.health
                pendingHurtTime = entity.hurtTime
                pendingTicks = 12
            }
            ActionResult.PASS
        }
    }

    override fun onDisable() {
        pendingTarget = null
        pendingTicks = 0
        lastMessageAt = 0L
    }

    @Flow
    private fun onPlayerUpdate(event: PlayerUpdateEvent) {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        if (mc.level == null) {
            pendingTarget = null
            pendingTicks = 0
            return
        }

        val target = pendingTarget ?: return
        if (target.isRemoved || pendingTicks <= 0) {
            pendingTarget = null
            pendingTicks = 0
            return
        }
        pendingTicks--

        // Wait for the server's entity update confirming damage.
        val wasHit = target.health + 0.001f < pendingHealth ||
            target.hurtTime > pendingHurtTime
        if (!wasHit) return

        pendingTarget = null
        pendingTicks = 0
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
                    "# Одна строка = один вариант сообщения. Ник атакованного игрока автоматически добавляется в начало.\\n" +
                    "хорошая игра!\\n" +
                    "GG!\\n"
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
