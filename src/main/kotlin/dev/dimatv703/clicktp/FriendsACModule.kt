package dev.dimatv703.clicktp

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import su.catlean.api.addon.feature.AddonModule
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object FriendsACModule : AddonModule("friends-ac", "misc", listOf("friendsac", "partyfriends")) {
    @Volatile
    private var active = false

    private val handledInvites = ConcurrentHashMap<String, Long>()

    // The server's suggested command is the reliable invite marker; surrounding wording can vary.
    private val acceptCommandPattern = Regex("""(?i)/party\s+accept\s+([A-Za-z0-9_]{1,16})(?![A-Za-z0-9_])""")

    init {
        ClientSendMessageEvents.ALLOW_CHAT.register { message ->
            if (active && message.trim().equals(".friends list", ignoreCase = true)) {
                Minecraft.getInstance().execute { showFriendList() }
                false
            } else {
                true
            }
        }

        // Listen at the chat-HUD layer so formatted/system/custom server messages are also observed.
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

    private fun handleIncomingMessage(message: String) {
        if (!active) return
        val inviter = acceptCommandPattern.find(message)
            ?.groupValues
            ?.getOrNull(1)
            ?.takeIf { it.isNotBlank() }
            ?: return

        if (!isCatLeanFriend(inviter)) return

        val now = System.currentTimeMillis()
        val key = inviter.lowercase(Locale.ROOT)
        val previous = handledInvites.putIfAbsent(key, now)
        if (previous != null && now - previous < 5_000L) return
        if (previous != null) handledInvites.replace(key, previous, now)

        Minecraft.getInstance().execute {
            if (!active) return@execute
            val mc = Minecraft.getInstance()
            val player = mc.player ?: return@execute
            if (mc.level == null || !isCatLeanFriend(inviter)) return@execute
            player.connection.sendCommand("party accept $inviter")
        }
    }

    private fun showFriendList() {
        val player = Minecraft.getInstance().player ?: return
        val friends = readCatLeanFriends()
        if (friends == null) {
            player.sendSystemMessage(Component.literal("§c[FriendsAC] Не удалось получить список друзей CatLean."))
            return
        }
        if (friends.isEmpty()) {
            player.sendSystemMessage(Component.literal("§e[FriendsAC] Список друзей CatLean пуст."))
            return
        }

        player.sendSystemMessage(Component.literal("§a[FriendsAC] Друзья CatLean (${friends.size}):"))
        friends.sortedBy(String::lowercase).forEach { friend ->
            player.sendSystemMessage(Component.literal("§7• §f$friend"))
        }
    }

    private fun readCatLeanFriends(): List<String>? {
        return try {
            val managerClass = Class.forName("su.catlean.client.services.proxy.ProxyManager")
            val instance = managerClass.getField("INSTANCE").get(null)
            val dataSource = managerClass.getMethod("getFriendsDataSource").invoke(instance)
            val items = dataSource.javaClass.getMethod("getItems").invoke(dataSource)
            (items as? Iterable<*>)?.mapNotNull { it as? String }?.distinct()
        } catch (_: ReflectiveOperationException) {
            null
        } catch (_: LinkageError) {
            null
        }
    }

    private fun isCatLeanFriend(name: String): Boolean {
        return try {
            val managerClass = Class.forName("su.catlean.client.services.FriendManager")
            val instance = managerClass.getField("INSTANCE").get(null)
            val check = managerClass.methods.firstOrNull {
                it.name == "checkContains" && it.parameterCount == 1 && it.parameterTypes[0] == String::class.java
            } ?: return false
            check.invoke(instance, name) as? Boolean ?: false
        } catch (_: ReflectiveOperationException) {
            false
        } catch (_: LinkageError) {
            false
        }
    }
}
