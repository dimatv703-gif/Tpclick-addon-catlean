package dev.dimatv703.clicktp;

import net.minecraft.client.Minecraft;
import su.catlean.api.addon.feature.AddonWidget;
import su.catlean.api.addon.feature.AddonWidgetContext;

public final class YaMuzikWidget extends AddonWidget {
    public YaMuzikWidget() {
        super("yamuzik");
    }

    @Override
    public void render(AddonWidgetContext context) {
        YandexMusicClient.Track track = YaMuzikState.getCurrent();
        if (track == null) {
            context.setBounds(0.0f, 0.0f);
            return;
        }

        Minecraft client = Minecraft.getInstance();
        String title = track.artists().isBlank() ? track.title() : track.artists() + " — " + track.title();
        int maxWidth = 220;
        while (!title.isEmpty() && client.font.width(title) > maxWidth) {
            title = title.substring(0, title.length() - 1);
        }
        String fullTitle = track.artists().isBlank() ? track.title() : track.artists() + " — " + track.title();
        if (!title.equals(fullTitle)) {
            while (!title.isEmpty() && client.font.width(title + "…") > maxWidth) {
                title = title.substring(0, title.length() - 1);
            }
            title += "…";
        }

        context.drawSingleLine(title);
        context.setBounds(client.font.width(title) + 8.0f, client.font.lineHeight + 4.0f);
    }

    @Override
    public void update() {
        // The widget reads the current track directly from YaMuzikState.
    }
}
