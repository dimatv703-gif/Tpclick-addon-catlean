package dev.dimatv703.clicktp;

import su.catlean.api.addon.feature.AddonModule;

public final class YaMuzikModule extends AddonModule {
    public static final YaMuzikModule INSTANCE = new YaMuzikModule();
    private YaMuzikModule() { super("yamuzik", "misc", new String[]{"yandexmusic", "ym"}); }
    @Override public void onDisable() { YaMuzikAudio.stop(); }
}
