package grami.qol.client;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Plays wav sounds. The volume can go past 100% (up to 1000%): above 100% the samples are boosted
 * and run through a soft limiter, which keeps quiet sounds audible even with the game volume turned down.
 */
public final class SoundPlayer {
    private SoundPlayer() {}

    /** Plays a built-in preset, or the user's own file when the preset is "Custom file". */
    public static void playChoice(String preset, String customPath, int volumePercent) {
        if (preset == null || preset.equals(SoundPresets.CUSTOM)) {
            play(customPath, volumePercent);
            return;
        }
        byte[] wav = SoundPresets.load(preset);
        if (wav != null) playBytes(wav, volumePercent);
    }

    public static void play(String path, int volumePercent) {
        if (path == null || path.isBlank()) return;
        Thread loader = new Thread(() -> {
            try {
                playBytes(Files.readAllBytes(Path.of(path.trim())), volumePercent);
            } catch (Exception e) {
                SbConfig.LOGGER.warn("Could not play sound '{}': {}", path, e.toString());
            }
        }, "cqol-sound-loader");
        loader.setDaemon(true);
        loader.start();
    }

    private static void playBytes(byte[] wav, int volumePercent) {
        Thread player = new Thread(() -> {
            try (AudioInputStream raw = AudioSystem.getAudioInputStream(new ByteArrayInputStream(wav))) {
                AudioFormat src = raw.getFormat();
                AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, src.getSampleRate(), 16,
                        src.getChannels(), src.getChannels() * 2, src.getSampleRate(), false);
                try (AudioInputStream in = AudioSystem.getAudioInputStream(pcm, raw)) {
                    byte[] data = in.readAllBytes();
                    applyGain(data, Math.max(0f, volumePercent / 100f));
                    AudioInputStream out = new AudioInputStream(new ByteArrayInputStream(data), pcm, data.length / pcm.getFrameSize());
                    Clip clip = AudioSystem.getClip();
                    clip.open(out);
                    clip.addLineListener(event -> {
                        if (event.getType() == LineEvent.Type.STOP) clip.close();
                    });
                    clip.start();
                }
            } catch (Exception e) {
                SbConfig.LOGGER.warn("Could not play sound: {}", e.toString());
            }
        }, "cqol-sound");
        player.setDaemon(true);
        player.start();
    }

    /** Scales 16-bit little-endian samples in place. */
    private static void applyGain(byte[] data, float gain) {
        for (int i = 0; i + 1 < data.length; i += 2) {
            float sample = (short) ((data[i] & 0xFF) | (data[i + 1] << 8)) / 32768f;
            float scaled = gain <= 1f ? sample * gain : (float) Math.tanh(sample * gain);
            int value = Math.max(-32768, Math.min(32767, Math.round(scaled * 32767f)));
            data[i] = (byte) value;
            data[i + 1] = (byte) (value >> 8);
        }
    }
}
