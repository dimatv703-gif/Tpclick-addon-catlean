package dev.dimatv703.clicktp;

import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.net.URL;
import java.net.URLConnection;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public final class YaMuzikAudio {
    private static final AtomicBoolean STOP = new AtomicBoolean(true);
    private static final AtomicLong GENERATION = new AtomicLong();
    private static volatile SourceDataLine line;
    private static volatile Thread worker;
    private static volatile float volume = 0.8f;
    private static volatile boolean paused = false;

    private YaMuzikAudio() {}

    public static synchronized void play(String url, Runnable started, Runnable finished,
                                          java.util.function.Consumer<String> error) {
        stop();
        long generation = GENERATION.incrementAndGet();
        STOP.set(false);
        paused = false;
        worker = new Thread(() -> {
            SourceDataLine output = null;
            try {
                URLConnection connection = new URL(url).openConnection();
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(30000);
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0 Safari/537.36");
                connection.setRequestProperty("Accept", "audio/mpeg,audio/*;q=0.9,*/*;q=0.8");
                try (BufferedInputStream network = new BufferedInputStream(connection.getInputStream(), 65536);
                     AudioInputStream encoded = AudioSystem.getAudioInputStream(network)) {
                    AudioFormat source = encoded.getFormat();
                    if (source.getChannels() < 1 || source.getChannels() > 2 || source.getSampleRate() <= 0) {
                        throw new UnsupportedAudioFileException("Неподдерживаемый формат: " + source);
                    }
                    AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                            source.getSampleRate(), 16, source.getChannels(),
                            source.getChannels() * 2, source.getSampleRate(), false);
                    try (AudioInputStream decoded = AudioSystem.getAudioInputStream(pcm, encoded)) {
                        DataLine.Info info = new DataLine.Info(SourceDataLine.class, pcm);
                        output = (SourceDataLine) AudioSystem.getLine(info);
                        line = output;
                        output.open(pcm, 65536);
                        output.start();
                        byte[] buffer = new byte[16384];
                        int read;
                        boolean announced = false;
                        while (generation == GENERATION.get() && !STOP.get()
                                && (read = decoded.read(buffer, 0, buffer.length)) != -1) {
                            if (read == 0) continue;
                            applyVolume(buffer, read, volume);
                            int offset = 0;
                            while (offset < read && generation == GENERATION.get() && !STOP.get()) {
                                offset += output.write(buffer, offset, read - offset);
                            }
                            if (!announced && generation == GENERATION.get() && !STOP.get()) {
                                announced = true;
                                started.run();
                            }
                        }
                        if (generation == GENERATION.get() && !STOP.get()) {
                            output.drain();
                            finished.run();
                        }
                    }
                }
            } catch (Exception | LinkageError e) {
                if (generation == GENERATION.get() && !STOP.get()) {
                    String detail = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                    error.accept("Ошибка аудио (" + e.getClass().getSimpleName() + "): " + detail);
                }
            } finally {
                if (output != null) {
                    try { output.stop(); } catch (Exception ignored) {}
                    try { output.flush(); } catch (Exception ignored) {}
                    try { output.close(); } catch (Exception ignored) {}
                }
                if (generation == GENERATION.get()) {
                    line = null;
                    STOP.set(true);
                }
            }
        }, "CatLean-YaMuzik-Audio");
        worker.setDaemon(true);
        worker.start();
    }

    public static synchronized void stop() {
        GENERATION.incrementAndGet();
        STOP.set(true);
        paused = false;
        SourceDataLine active = line;
        if (active != null) {
            try { active.stop(); } catch (Exception ignored) {}
            try { active.flush(); } catch (Exception ignored) {}
            try { active.close(); } catch (Exception ignored) {}
        }
        Thread thread = worker;
        if (thread != null && thread != Thread.currentThread()) thread.interrupt();
        worker = null;
    }

    public static void togglePause() {
        SourceDataLine active = line;
        if (active == null) return;
        paused = !paused;
        if (paused) active.stop(); else active.start();
    }

    public static boolean isPaused() { return paused; }
    public static float getVolume() { return volume; }

    public static void setVolume(float value) {
        volume = Math.max(0f, Math.min(1f, value));
    }

    public static boolean isPlaying() {
        SourceDataLine active = line;
        return active != null && !STOP.get();
    }

    private static void applyVolume(byte[] data, int length, float gain) {
        for (int i = 0; i + 1 < length; i += 2) {
            int sample = (short) ((data[i + 1] << 8) | (data[i] & 0xff));
            sample = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, (int) (sample * gain)));
            data[i] = (byte) sample;
            data[i + 1] = (byte) (sample >> 8);
        }
    }
}
