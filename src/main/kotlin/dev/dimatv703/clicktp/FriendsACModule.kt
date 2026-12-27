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

    // Match explicit party invitation messages, including the server's Russian wording.
    private val invitePatterns = listOf(
        Regex("""(?i)^\\s*(?:вы\\s+получили\\s+)?приглашение\\s+от\\s+([A-Za-z0-9_]{1,16})\\b"""),
        Regex("""(?i)^\\s*(?:игрок\\s+)?([A-Za-z0-9_]{1,16})\\s+(?:пригласил(?:\\(а\\))?|приглашает|зов[её]т)\\s+(?:вас\\s+)?(?:в\\s+)?(?:свою\\s+)?(?:пати|группу|party|group)\\b"""),
        Regex("""(?i)^\\s*([A-Za-z0-9_]{1,16})\\s+invited\\s+you\\s+to\\s+(?:their\\s+)?(?:party|group)\\b"""),
        Regex("""(?i)^\\s*(?:приглашение\\s+в\\s+(?:пати|группу|party|group)\\s+от|(?:пати|группа|party|group)\\s+invite\\s+from)\\s+([A-Za-z0-9_]{1,16})\\b"""),
        Regex("""(?i)^\\s*you\\s+have\\s+been\\s+invited\\s+to\\s+(?:the\\s+)?(?:party|group)\\s+by\\s+([A-Za-z0-9_]{1,16})\\b""")
    )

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

        // This lookup uses CatLean's own Friends list (the same list used by its UI).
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
        for (pattern in invitePatterns) {
            val match = pattern.find(message) ?: continue
            return match.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() }
        }
        return null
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
