package dev.dimatv703.clicktp

import net.minecraft.client.Minecraft
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket
import su.catlean.api.addon.feature.AddonModule
import su.catlean.api.event.events.network.ReceivePacket
import su.catlean.gofra.Flow
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object FriendsACModule : AddonModule("friends-ac", "misc", listOf("friendsac", "partyfriends")) {
    @Volatile
    private var active = false

    private val handledInvites = ConcurrentHashMap<String, Long>()

    // Accept only messages that contain both an invitation context and the server's accept command.
    private val acceptCommandPattern = Regex("""(?i)/party\\s+accept\\s+([A-Za-z0-9_]{1,16})\\b""")
    private val invitationContextPattern = Regex("""(?i)(приглаш\\w*|приглас\\w*|invite\\w*|invited\\b|invitation\\b)""")

    override fun onEnable() {
        active = true
        handledInvites.clear()
    }

    override fun onDisable() {
        active = false
        handledInvites.clear()
    }

    @Flow
    private fun onReceivePacket(event: ReceivePacket) {
        if (!active) return
        val packet = event.packet as? ClientboundSystemChatPacket ?: return
        val message = packet.content().string.trim()
        val inviter = extractInviter(message) ?: return

        if (!isCatLeanFriend(inviter)) return

        val now = System.currentTimeMillis()
        val previous = handledInvites.put(inviter.lowercase(Locale.ROOT), now)
        if (previous != null && now - previous < 5_000L) return

        Minecraft.getInstance().execute {
            if (!active) return@execute
            val player = Minecraft.getInstance().player ?: return@execute
            if (Minecraft.getInstance().level == null || !isCatLeanFriend(inviter)) return@execute
            player.connection.sendCommand("party accept $inviter")
        }
    }

    private fun extractInviter(message: String): String? {
        if (!invitationContextPattern.containsMatchIn(message)) return null
        return acceptCommandPattern.find(message)
            ?.groupValues
            ?.getOrNull(1)
            ?.takeIf { it.isNotBlank() }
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
