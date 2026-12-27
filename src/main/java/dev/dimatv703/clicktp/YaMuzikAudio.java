package dev.dimatv703.clicktp;

import javax.sound.sampled.*;
import java.net.URL;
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

    public static synchronized void play(String url, Runnable finished, java.util.function.Consumer<String> error) {
        stop();
        long generation = GENERATION.incrementAndGet();
        STOP.set(false);
        paused = false;
        worker = new Thread(() -> {
            try (AudioInputStream encoded = AudioSystem.getAudioInputStream(new URL(url))) {
                AudioFormat source = encoded.getFormat();
                AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                        source.getSampleRate(), 16, source.getChannels(),
                        source.getChannels() * 2, source.getSampleRate(), false);
                try (AudioInputStream decoded = AudioSystem.getAudioInputStream(pcm, encoded)) {
                    DataLine.Info info = new DataLine.Info(SourceDataLine.class, pcm);
                    SourceDataLine output = (SourceDataLine) AudioSystem.getLine(info);
                    line = output;
                    output.open(pcm);
                    output.start();
                    byte[] buffer = new byte[16384];
                    int read;
                    while (generation == GENERATION.get() && !STOP.get() && (read = decoded.read(buffer, 0, buffer.length)) != -1) {
                        applyVolume(buffer, read, volume);
                        output.write(buffer, 0, read);
                    }
                    output.drain();
                    output.stop();
                    output.close();
                    if (generation == GENERATION.get() && !STOP.get()) finished.run();
                }
            } catch (Exception e) {
                if (generation == GENERATION.get() && !STOP.get()) error.accept("Не удалось воспроизвести трек: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            } finally {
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
            active.stop();
            active.flush();
            active.close();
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
        return active != null && active.isRunning() && !STOP.get();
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
