package dev.dimatv703.clicktp;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;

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
            Bitstream bitstream = null;
            try {
                URLConnection connection = new URL(url).openConnection();
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(30000);
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0 Safari/537.36");
                connection.setRequestProperty("Accept", "audio/mpeg,audio/*;q=0.9,*/*;q=0.8");
                String contentType = connection.getContentType();
                bitstream = new Bitstream(new BufferedInputStream(connection.getInputStream(), 65536));
                Decoder decoder = new Decoder();
                boolean announced = false;
                Header header;
                while (generation == GENERATION.get() && !STOP.get() && (header = bitstream.readFrame()) != null) {
                    try {
                        SampleBuffer samples = (SampleBuffer) decoder.decodeFrame(header, bitstream);
                        int channels = samples.getChannelCount();
                        int sampleRate = samples.getSampleFrequency();
                        if (channels < 1 || channels > 2 || sampleRate <= 0) {
                            throw new UnsupportedAudioFileException("Неподдерживаемый MP3-параметр: " + sampleRate + " Hz, каналов: " + channels);
                        }
                        if (output == null) {
                            AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                                    sampleRate, 16, channels, channels * 2, sampleRate, false);
                            DataLine.Info info = new DataLine.Info(SourceDataLine.class, pcm);
                            output = (SourceDataLine) AudioSystem.getLine(info);
                            line = output;
                            output.open(pcm, 65536);
                            output.start();
                        }
                        short[] pcmSamples = samples.getBuffer();
                        int count = samples.getBufferLength();
                        byte[] pcmBytes = new byte[count * 2];
                        float gain = volume;
                        for (int i = 0; i < count; i++) {
                            int sample = Math.max(Short.MIN_VALUE,
                                    Math.min(Short.MAX_VALUE, (int) (pcmSamples[i] * gain)));
                            pcmBytes[i * 2] = (byte) sample;
                            pcmBytes[i * 2 + 1] = (byte) (sample >> 8);
                        }
                        int offset = 0;
                        while (offset < pcmBytes.length && generation == GENERATION.get() && !STOP.get()) {
                            offset += output.write(pcmBytes, offset, pcmBytes.length - offset);
                        }
                        if (!announced && generation == GENERATION.get() && !STOP.get()) {
                            announced = true;
                            started.run();
                        }
                    } finally {
                        bitstream.closeFrame();
                    }
                }
                if (!announced) {
                    throw new UnsupportedAudioFileException("В ответе нет декодируемых MP3-кадров (Content-Type: "
                            + (contentType == null ? "не указан" : contentType) + "). Возможно, сервер вернул HTML/ошибку вместо аудио.");
                }
                if (generation == GENERATION.get() && !STOP.get() && output != null) {
                    output.drain();
                    finished.run();
                }
            } catch (Exception | LinkageError e) {
                if (generation == GENERATION.get() && !STOP.get()) {
                    String detail = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                    error.accept("Ошибка аудио (" + e.getClass().getSimpleName() + "): " + detail);
                }
            } finally {
                if (bitstream != null) {
                    try { bitstream.close(); } catch (Exception ignored) {}
                }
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
}
