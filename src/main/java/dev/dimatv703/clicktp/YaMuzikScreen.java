package dev.dimatv703.clicktp;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.awt.Desktop;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

public final class YaMuzikScreen extends Screen {
    private final Screen parent;
    private final List<YandexMusicClient.Track> tracks = new ArrayList<>();
    private String status = YandexMusicClient.isAuthorized() ? "Аккаунт авторизован" : "Войди через код Яндекса";
    private EditBox search;
    private int page = 0;

    public YaMuzikScreen(Screen parent) {
        super(Component.literal("YaMuzik"));
        this.parent = parent;
    }

    @Override protected void init() {
        int left = width / 2 - 150;
        addRenderableWidget(Button.builder(Component.literal("Войти по коду"), b -> login()).bounds(left, 42, 145, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Моя волна"), b -> loadWave()).bounds(left + 155, 42, 145, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Лайкнутые"), b -> loadLikes()).bounds(left, 68, 145, 20).build());
        addRenderableWidget(Button.builder(Component.literal("⏮"), b -> previous()).bounds(left + 155, 68, 45, 20).build());
        addRenderableWidget(Button.builder(Component.literal("⏯"), b -> togglePause()).bounds(left + 205, 68, 45, 20).build());
        addRenderableWidget(Button.builder(Component.literal("⏭"), b -> next()).bounds(left + 255, 68, 45, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Громкость −"), b -> YaMuzikAudio.setVolume(YaMuzikAudio.getVolume() - 0.1f)).bounds(left, 350, 95, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Громкость +"), b -> YaMuzikAudio.setVolume(YaMuzikAudio.getVolume() + 0.1f)).bounds(left + 205, 350, 95, 20).build());
        search = new EditBox(font, left, 96, 220, 20, Component.literal("Поиск"));
        search.setHint(Component.literal("Название или исполнитель"));
        addRenderableWidget(search);
        addRenderableWidget(Button.builder(Component.literal("Найти"), b -> search()).bounds(left + 225, 96, 75, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose()).bounds(left + 100, height - 34, 100, 20).build());
        refreshTrackButtons();
    }

    private void login() {
        status = "Запрашиваю код авторизации...";
        YandexMusicClient.beginDeviceLogin(code -> Minecraft.getInstance().execute(() -> {
            status = "Код: " + code.userCode() + " — открой " + code.verificationUrl();
            try { if (Desktop.isDesktopSupported()) Desktop.getDesktop().browse(URI.create(code.verificationUrl())); } catch (Exception ignored) {}
        }), result -> Minecraft.getInstance().execute(() -> status = result));
    }

    private void search() {
        String query = search.getValue().trim();
        if (query.isEmpty()) return;
        status = "Ищу треки...";
        runLoad(() -> YandexMusicClient.search(query));
    }
    private void loadLikes() { status = "Загружаю лайкнутые..."; runLoad(YandexMusicClient::likedTracks); }
    private void loadWave() { status = "Загружаю Мою волну..."; runLoad(YandexMusicClient::myWave); }

    private void runLoad(java.util.concurrent.Callable<List<YandexMusicClient.Track>> task) {
        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            try { return task.call(); } catch (Exception e) { throw new RuntimeException(e); }
        }).whenComplete((loaded, error) -> Minecraft.getInstance().execute(() -> {
            if (error != null) status = "Ошибка: " + (error.getCause() == null ? error.getMessage() : error.getCause().getMessage());
            else { tracks.clear(); tracks.addAll(loaded); page = 0; status = "Треков: " + tracks.size(); refreshTrackButtons(); }
        }));
    }

    private void refreshTrackButtons() {
        // Track buttons are rebuilt when the list is loaded; the first five results are shown.
        int left = width / 2 - 150;
        for (var widget : List.copyOf(children())) {
            if (widget instanceof Button button && button.getMessage().getString().startsWith("▶ ")) removeWidget(button);
        }
        for (int i = 0; i < Math.min(5, tracks.size()); i++) {
            final int index = i;
            YandexMusicClient.Track track = tracks.get(i);
            String label = "▶ " + track.artists() + " — " + track.title();
            if (label.length() > 38) label = label.substring(0, 37) + "…";
            addRenderableWidget(Button.builder(Component.literal(label), b -> play(index))
                    .bounds(left, 124 + i * 23, 300, 20).build());
        }
    }

    private void play(int index) {
        if (index < 0 || index >= tracks.size()) return;
        page = index;
        YandexMusicClient.Track track = tracks.get(index);
        status = "Подключаю: " + track;
        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            try { return YandexMusicClient.streamUrl(track); } catch (Exception e) { throw new RuntimeException(e); }
        }).whenComplete((url, error) -> Minecraft.getInstance().execute(() -> {
            if (error != null) status = "Ошибка аудио: " + error.getCause().getMessage();
            else {
                status = "Сейчас играет: " + track;
                YaMuzikState.setCurrent(track);
                YaMuzikAudio.play(url, () -> Minecraft.getInstance().execute(this::next),
                        message -> Minecraft.getInstance().execute(() -> status = message));
            }
        }));
    }
    private void next() { if (!tracks.isEmpty()) play((page + 1) % tracks.size()); }
    private void previous() { if (!tracks.isEmpty()) play((page - 1 + tracks.size()) % tracks.size()); }
    private void togglePause() {
        YaMuzikAudio.togglePause();
        status = YaMuzikAudio.isPaused() ? "Пауза" : "Воспроизведение";
    }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, title, width / 2, 18, 0xFFFFFFFF);
        graphics.centeredText(font, Component.literal(status), width / 2, height - 58, 0xFFFFFFFF);
        graphics.centeredText(font, Component.literal("Громкость: " + Math.round(YaMuzikAudio.getVolume() * 100) + "%"), width / 2, height - 44, 0xFFFFFFFF);
    }

    @Override public void onClose() {
        Minecraft.getInstance().gui.setScreen(parent);
    }
    @Override public boolean isPauseScreen() { return false; }
}
