package dev.dimatv703.clicktp

import net.fabricmc.loader.api.FabricLoader
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import su.catlean.api.addon.feature.AddonModule
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.io.path.exists
import kotlin.io.path.readLines
import kotlin.io.path.writeText

object TrollModule : AddonModule("troll", "misc", listOf("trollmessage")) {
    private var delaySeconds by setting("Delay", 5, 1..30)
    private var serverMode by setting("Server", ChatMode.FUNNY_GAME)

    private val messageFile: Path
        get() = FabricLoader.getInstance().gameDir
            .resolve("CatleanAddons")
            .resolve("ebattesratte.txt")

    init {
        // Client-side command: .troll <player>. The command itself is never sent to the server.
        ClientSendMessageEvents.ALLOW_CHAT.register { message ->
            if (!message.startsWith(".troll", ignoreCase = true)) {
                true
            } else {
                handleCommand(message)
                false
            }
        }
    }

    private fun handleCommand(input: String) {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        if (mc.level == null || player.connection == null) return

        val parts = input.trim().split(Regex("\\s+"), limit = 2)
        if (parts.size != 2 || !parts[0].equals(".troll", ignoreCase = true)) {
            player.displayClientMessage(Component.literal("Использование: .troll <ник>"), false)
            return
        }

        val targetName = parts[1].trim()
        if (!targetName.matches(Regex("[A-Za-z0-9_]{1,16}"))) {
            player.displayClientMessage(Component.literal("Некорректный ник игрока."), false)
            return
        }

        val line = loadMessages().randomOrNull()
        if (line == null) {
            player.displayClientMessage(Component.literal("Файл ebattesratte.txt пуст или недоступен."), false)
            return
        }

        val message = line.replace("%player%", targetName).trim().take(200)
        if (message.isEmpty()) {
            player.displayClientMessage(Component.literal("Сообщение пустое."), false)
            return
        }

        val playerId = player.uuid
        val waitSeconds = delaySeconds
        val selectedMode = serverMode
        player.displayClientMessage(Component.literal("Troll для $targetName отправится через $waitSeconds сек."), false)

        CompletableFuture.delayedExecutor(waitSeconds.toLong(), TimeUnit.SECONDS).execute {
            mc.execute {
                val current = mc.player
                if (current == null || current.uuid != playerId || mc.level == null) return@execute
                when (selectedMode) {
                    ChatMode.FUNNY_GAME -> current.connection.sendChat("!$message")
                    ChatMode.OLD_SERVER -> current.connection.sendChat(">$message")
                    ChatMode.LOCAL -> current.connection.sendChat(message)
                    ChatMode.DIRECT_MESSAGE -> current.connection.sendCommand("msg $targetName $message")
                }
                current.displayClientMessage(Component.literal("Troll-сообщение отправлено для $targetName."), false)
            }
        }
    }

    private fun loadMessages(): List<String> {
        return try {
            Files.createDirectories(messageFile.parent)
            if (!messageFile.exists()) {
                messageFile.writeText(
                    "# Одна строка = один вариант сообщения. Используй %player% для ника цели.\n" +
                    "%player%, хорошая игра!\n" +
                    "GG, %player%!\n"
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
