package dev.dimatv703.clicktp;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class YaMuzikClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("clicktp_catlean", "yamuzik"));
    private static KeyMapping openMenu;

    @Override public void onInitializeClient() {
        openMenu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.clicktp_catlean.yamuzik", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_Y, CATEGORY));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("clicktp_catlean", "yamuzik_widget"), (graphics, delta) -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player == null || client.gui.screen() != null || YaMuzikState.getCurrent() == null) return;
            String title = YaMuzikState.getCurrent().title();
            int maxWidth = 220;
            if (client.font.width(title) > maxWidth) {
                while (!title.isEmpty() && client.font.width(title + "…") > maxWidth)
                    title = title.substring(0, title.length() - 1);
                title += "…";
            }
            int widgetWidth = client.font.width(title) + 16;
            graphics.fill(8, 8, 8 + widgetWidth, 29, 0xB9000000);
            graphics.text(client.font, title, 16, 15, 0xFFFFFFFF, true);
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.consumeClick()) {
                if (client.player != null && !(client.gui.screen() instanceof YaMuzikScreen)) {
                    client.gui.setScreen(new YaMuzikScreen(client.gui.screen()));
                }
            }
        });
    }
}
