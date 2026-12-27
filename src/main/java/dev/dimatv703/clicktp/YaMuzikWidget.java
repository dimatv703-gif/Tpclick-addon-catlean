package dev.dimatv703.clicktp;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import su.catlean.api.addon.feature.AddonWidget;
import su.catlean.api.addon.feature.AddonWidgetContext;

import java.awt.Color;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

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
        String fullTitle = track.artists().isBlank()
                ? track.title()
                : track.artists() + " — " + track.title();
        String title = fullTitle;
        int maxWidth = 220;
        while (!title.isEmpty() && client.font.width(title) > maxWidth) {
            title = title.substring(0, title.length() - 1);
        }
        if (!title.equals(fullTitle)) {
            while (!title.isEmpty() && client.font.width(title + "…") > maxWidth) {
                title = title.substring(0, title.length() - 1);
            }
            title += "…";
        }

        // Call Widget.render(GuiGraphicsExtractor, String, float, float, Color)
        // directly. AddonWidgetContext.drawSingleLine intentionally draws CatLean's
        // standard plate, icon and divider, so it must not be used here.
        boolean rendered = drawTextOnly(context, title);
        if (!rendered) {
            // Do not fall back to drawSingleLine: that would reintroduce the unwanted icon.
            context.setBounds(0.0f, 0.0f);
            return;
        }
        context.setBounds(client.font.width(title) + 4.0f, client.font.lineHeight + 2.0f);
    }

    private boolean drawTextOnly(AddonWidgetContext context, String text) {
        try {
            Field adapterField = context.getClass().getField("addonWidgetAdapter");
            Field graphicsField = context.getClass().getField("guiGraphicsExtractor");
            Object adapter = adapterField.get(context);
            GuiGraphicsExtractor graphics = (GuiGraphicsExtractor) graphicsField.get(context);

            float x = ((Number) adapter.getClass().getMethod("getAmount3").invoke(adapter)).floatValue();
            float y = ((Number) adapter.getClass().getMethod("getAmount4").invoke(adapter)).floatValue();

            Method plainTextRenderer = adapter.getClass().getMethod(
                    "render", GuiGraphicsExtractor.class, String.class, float.class, float.class, Color.class
            );
            plainTextRenderer.invoke(adapter, graphics, text, x + 1.0f, y + 1.0f, Color.WHITE);
            return true;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false;
        }
    }

    @Override
    public void update() {
        // The widget reads the current track directly from YaMuzikState.
    }
}
