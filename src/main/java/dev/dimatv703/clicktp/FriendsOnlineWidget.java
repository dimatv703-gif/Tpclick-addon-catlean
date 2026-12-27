package dev.dimatv703.clicktp;

import net.minecraft.client.Minecraft;
import su.catlean.api.addon.feature.AddonWidget;
import su.catlean.api.addon.feature.AddonWidgetContext;

import java.util.List;

public final class FriendsOnlineWidget extends AddonWidget {
    public FriendsOnlineWidget() {
        super("friends-online");
    }

    @Override
    public void render(AddonWidgetContext context) {
        Minecraft client = Minecraft.getInstance();
        List<String> friends = FriendsACModule.INSTANCE.getOnlineFriends();
        String line;
        if (client.player == null || client.level == null) {
            line = "Friends: not connected";
        } else if (friends.isEmpty()) {
            line = "Friends online: 0";
        } else {
            String names = String.join(", ", friends);
            line = "Friends online (" + friends.size() + "): " + names;
        }

        int maxWidth = 240;
        while (!line.isEmpty() && client.font.width(line) > maxWidth) {
            line = line.substring(0, line.length() - 1);
        }
        if (!line.equals(client.player == null || client.level == null
                ? "Friends: not connected"
                : friends.isEmpty() ? "Friends online: 0"
                : "Friends online (" + friends.size() + "): " + String.join(", ", friends))) {
            while (!line.isEmpty() && client.font.width(line + "…") > maxWidth) {
                line = line.substring(0, line.length() - 1);
            }
            line += "…";
        }

        context.drawSingleLine("♧  " + line);
        context.setBounds(client.font.width("♧  " + line) + 4.0f, client.font.lineHeight + 2.0f);
    }

    @Override
    public void update() {
    }
}
