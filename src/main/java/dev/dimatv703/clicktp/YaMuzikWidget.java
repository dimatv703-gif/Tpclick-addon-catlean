package dev.dimatv703.clicktp;

import net.minecraft.client.Minecraft;
import su.catlean.api.addon.feature.AddonWidget;
import su.catlean.api.addon.feature.AddonWidgetContext;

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
        String title = track.artists().isBlank()
                ? track.title()
                : track.artists() + " — " + track.title();
        int maxWidth = 220;
        while (!title.isEmpty() && client.font.width(title) > maxWidth) {
            title = title.substring(0, title.length() - 1);
        }
        String fullTitle = track.artists().isBlank()
                ? track.title()
                : track.artists() + " — " + track.title();
        if (!title.equals(fullTitle)) {
            while (!title.isEmpty() && client.font.width(title + "…") > maxWidth) {
                title = title.substring(0, title.length() - 1);
            }
            title += "…";
        }

        // CatLean's drawSingleLine adds its default icon and divider.
        // Use the adapter's plain text renderer so this widget contains only the track label.
        if (!drawPlainText(context, title)) {
            context.drawSingleLine(title);
        }
        context.setBounds(client.font.width(title) + 4.0f, client.font.lineHeight + 2.0f);
    }

    private boolean drawPlainText(AddonWidgetContext context, String text) {
        try {
            Field adapterField = context.getClass().getField("addonWidgetAdapter");
            Field graphicsField = context.getClass().getField("guiGraphicsExtractor");
            Object adapter = adapterField.get(context);
            Object graphics = graphicsField.get(context);

            float x = ((Number) adapter.getClass().getMethod("getAmount3").invoke(adapter)).floatValue();
            float y = ((Number) adapter.getClass().getMethod("getAmount4").invoke(adapter)).floatValue();

            for (Method method : adapter.getClass().getMethods()) {
                Class<?>[] types = method.getParameterTypes();
                if (method.getName().equals("render")
                        && types.length == 5
                        && types[0].isInstance(graphics)
                        && types[1] == String.class
                        && types[2] == float.class
                        && types[3] == float.class
                        && types[4] == int.class) {
                    method.invoke(adapter, graphics, text, x + 2.0f, y + 1.0f, 0xFFFFFFFF);
                    return true;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Keep compatibility with API builds that do not expose the plain renderer.
        }
        return false;
    }

    @Override
    public void update() {
        // The widget reads the current track directly from YaMuzikState.
    }
}
