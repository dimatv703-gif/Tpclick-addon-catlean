package dev.dimatv703.clicktp

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import net.minecraft.client.player.LocalPlayer
import net.minecraft.network.chat.Component
import su.catlean.api.addon.feature.AddonModule
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object FriendsACModule : AddonModule("friends-ac", "misc", listOf("friendsac", "partyfriends")) {
    @Volatile
    private var active = false

    private val handledInvites = ConcurrentHashMap<String, Long>()
    private val friendLock = Any()
    private val friendsFile: Path = FabricLoader.getInstance().configDir
        .resolve("catlean-addons")
        .resolve("friends-ac.txt")
    private val localFriends = ConcurrentHashMap<String, String>().apply {
        try {
            if (Files.exists(friendsFile)) {
                Files.readAllLines(friendsFile).map(String::trim)
                    .filter { it.matches(Regex("[A-Za-z0-9_]{1,16}")) }
                    .forEach { put(it.lowercase(Locale.ROOT), it) }
            }
        } catch (_: Exception) {
            // Keep the in-memory list usable even if the config file cannot be read.
        }
    }

    private val acceptCommandPattern = Regex("""(?i)/party\s+accept\s+([A-Za-z0-9_]{1,16})(?![A-Za-z0-9_])""")

    init {
        ClientSendMessageEvents.ALLOW_CHAT.register { message ->
            if (message.trim().startsWith(".friends", ignoreCase = true)) {
                Minecraft.getInstance().execute { handleFriendsCommand(message.trim()) }
                false
            } else {
                true
            }
        }

        ClientReceiveMessageEvents.GAME.register { message, _ ->
            handleIncomingMessage(message.string)
        }
        ClientReceiveMessageEvents.CHAT.register { message, _, _, _, _ ->
            handleIncomingMessage(message.string)
        }
    }

    override fun onEnable() {
        active = true
        handledInvites.clear()
    }

    override fun onDisable() {
        active = false
        handledInvites.clear()
    }

    private fun handleFriendsCommand(command: String) {
        val player = Minecraft.getInstance().player ?: return
        val args = command.split(Regex("\\s+"))
        if (args.size == 2 && args[0].equals(".friends", true) && args[1].equals("list", true)) {
            val names = synchronized(friendLock) { localFriends.values.sortedBy { it.lowercase(Locale.ROOT) } }
            if (names.isEmpty()) {
                player.sendSystemMessage(Component.literal("§e[FriendsAC] Список друзей пуст. Добавь игрока: .friends add ник"))
            } else {
                player.sendSystemMessage(Component.literal("§a[FriendsAC] Твои друзья (" + names.size + "):"))
                names.forEach { player.sendSystemMessage(Component.literal("§7• §f$it")) }
            }
            return
        }

        if (args.size == 3 && args[0].equals(".friends", true)) {
            val name = args[2]
            if (!name.matches(Regex("[A-Za-z0-9_]{1,16}"))) {
                player.sendSystemMessage(Component.literal("§c[FriendsAC] Неверный ник. Используй .friends add ник"))
                return
            }
            when (args[1].lowercase(Locale.ROOT)) {
                "add" -> {
                    val added = synchronized(friendLock) {
                        val key = name.lowercase(Locale.ROOT)
                        if (localFriends.containsKey(key)) false
                        else {
                            localFriends[key] = name
                            saveFriends()
                            true
                        }
                    }
                    player.sendSystemMessage(Component.literal(if (added) "§a[FriendsAC] $name добавлен в список." else "§e[FriendsAC] $name уже есть в списке."))
                }
                "rem", "remove" -> {
                    val removed = synchronized(friendLock) {
                        val existed = localFriends.remove(name.lowercase(Locale.ROOT)) != null
                        if (existed) saveFriends()
                        existed
                    }
                    player.sendSystemMessage(Component.literal(if (removed) "§a[FriendsAC] $name удалён из списка." else "§e[FriendsAC] $name не найден в списке."))
                }
                else -> showFriendsHelp(player)
            }
            return
        }

        showFriendsHelp(player)
    }

    private fun showFriendsHelp(player: LocalPlayer) {
        player.sendSystemMessage(Component.literal("§e[FriendsAC] Команды: .friends list, .friends add ник, .friends rem ник"))
    }

    private fun saveFriends() {
        try {
            Files.createDirectories(friendsFile.parent)
            val lines = localFriends.values.sortedBy { it.lowercase(Locale.ROOT) }
            Files.write(
                friendsFile,
                lines,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
            )
        } catch (_: Exception) {
            // The current session list remains available; changes are retried on the next edit.
        }
    }

    private fun handleIncomingMessage(message: String) {
        if (!active) return
        val inviter = acceptCommandPattern.find(message)?.groupValues?.getOrNull(1) ?: return
        if (!isFriend(inviter)) return

        val now = System.currentTimeMillis()
        val key = inviter.lowercase(Locale.ROOT)
        val previous = handledInvites.putIfAbsent(key, now)
        if (previous != null && now - previous < 5_000L) return
        if (previous != null) handledInvites.replace(key, previous, now)

        Minecraft.getInstance().execute {
            if (!active) return@execute
            val mc = Minecraft.getInstance()
            val player = mc.player ?: return@execute
            if (mc.level == null || !isFriend(inviter)) return@execute
            player.connection.sendCommand("party accept $inviter")
        }
    }

    private fun isFriend(name: String): Boolean =
        synchronized(friendLock) { localFriends.containsKey(name.lowercase(Locale.ROOT)) }
}
