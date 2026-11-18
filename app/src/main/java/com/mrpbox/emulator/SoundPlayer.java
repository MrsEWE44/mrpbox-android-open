package com.mrpbox.emulator;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.MediaPlayer;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Plays the sound buffers passed by the MRP runtime.
 *
 * <p>The runtime gives us raw bytes and a type.  The type enum is not reliable
 * across MRP SDK versions, so the real format is detected from the data header
 * whenever possible.  MIDI/WAV/MP3/AMR/M4A/FLAC are played through MediaPlayer,
 * while raw 8 kHz 16-bit PCM uses AudioTrack.</p>
 *
 * <p>Each sound type has its own MediaPlayer, so background music and sound
 * effects can overlap.  All methods are serialized by the activity's dedicated
 * sound thread, never by the UI thread.</p>
 */
final class SoundPlayer {
    private static final int SLOT_COUNT = 8;
    private static final int PCM_SAMPLE_RATE = 8000;

    private final Context context;
    private final MediaPlayer[] players = new MediaPlayer[SLOT_COUNT];
    private final File[] tempFiles = new File[SLOT_COUNT];
    private final boolean[] paused = new boolean[SLOT_COUNT];

    private final AudioTrack[] pcmTracks = new AudioTrack[SLOT_COUNT];
    private final Thread[] pcmThreads = new Thread[SLOT_COUNT];
    private final boolean[] pcmPaused = new boolean[SLOT_COUNT];
    private final boolean[] pcmLooping = new boolean[SLOT_COUNT];
    private final boolean[] pcmRunning = new boolean[SLOT_COUNT];
    private volatile boolean muted;

    SoundPlayer(Context context) {
        this.context = context.getApplicationContext();
    }

    synchronized void setMuted(boolean value) {
        muted = value;
        if (value) {
            stopAll();
        }
    }

    synchronized boolean isMuted() {
        return muted;
    }

    synchronized int play(int type, byte[] data, int loop) {
        if (muted) {
            return 0;
        }
        if (data == null || data.length == 0) {
            return -1;
        }

        String format = detectFormat(type, data);
        if ("wav".equals(format) && isImaAdpcmWav(data)) {
            /*
             * Android's MediaPlayer/MediaCodec does not decode IMA ADPCM
             * WAV on many devices (the PvZ resource pack uses this format),
             * so decode it to PCM ourselves.
             */
            int rc = playImaAdpcm(slotFor(type), data, loop == 1);
            if (rc == 0) {
                return 0;
            }
        }
        if ("pcm".equals(format)) {
            return playPcm(PCM_SAMPLE_RATE, slotFor(type), data, loop == 1);
        }

        int slot = slotFor(type);
        stopSlot(slot);

        File file = null;
        FileOutputStream out = null;
        try {
            File dir = new File(context.getCacheDir(), "mrpbox-sound");
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IOException("cannot create sound cache");
            }
            file = new File(dir, "sound_" + slot + "." + extensionFor(format));
            if (file.exists() && !file.delete()) {
                throw new IOException("cannot replace sound cache");
            }
            out = new FileOutputStream(file);
            out.write(data);
            out.close();
            out = null;

            if (!startMediaPlayer(slot, file, loop == 1, true)
                    && !startMediaPlayer(slot, file, loop == 1, false)) {
                throw new IOException("MediaPlayer rejected " + format);
            }
            paused[slot] = false;
            tempFiles[slot] = file;
            return 0;
        } catch (Exception e) {
            if (out != null) {
                try {
                    out.close();
                } catch (IOException ignored) {
                }
            }
            releaseSlot(slot);
            if (file != null) {
                file.delete();
            }
            return -1;
        }
    }

    synchronized int stop(int type) {
        if (type >= 0 && type < SLOT_COUNT) {
            stopSlot(type);
        } else {
            stopAll();
        }
        return 0;
    }

    synchronized void pause() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            MediaPlayer player = players[i];
            if (player != null) {
                try {
                    if (player.isPlaying()) {
                        player.pause();
                        paused[i] = true;
                    }
                } catch (IllegalStateException ignored) {
                }
            }
        }
        for (int i = 0; i < SLOT_COUNT; i++) {
            AudioTrack track = pcmTracks[i];
            if (track != null) {
                try {
                    if (track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
                        track.pause();
                        pcmPaused[i] = true;
                    }
                } catch (IllegalStateException ignored) {
                }
            }
        }
    }

    synchronized void resume() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            MediaPlayer player = players[i];
            if (player != null && paused[i]) {
                try {
                    player.start();
                } catch (IllegalStateException ignored) {
                }
                paused[i] = false;
            }
        }
        for (int i = 0; i < SLOT_COUNT; i++) {
            AudioTrack track = pcmTracks[i];
            if (track != null && pcmPaused[i]) {
                try {
                    track.play();
                } catch (IllegalStateException ignored) {
                }
                pcmPaused[i] = false;
            }
        }
    }

    synchronized void release() {
        stopAll();
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (players[i] != null) {
                players[i].release();
                players[i] = null;
            }
            if (tempFiles[i] != null) {
                tempFiles[i].delete();
                tempFiles[i] = null;
            }
        }
    }

    /**
     * Starts a fresh MediaPlayer for one slot.  The first attempt uses
     * AudioAttributes (the modern routing API).  If the device/codec rejects
     * it, a second attempt falls back to the legacy stream type.  A new
     * MediaPlayer instance is used for each attempt because a player that
     * failed during prepare/setDataSource cannot be reused reliably.
     */
    private boolean startMediaPlayer(int slot, File file, boolean loop, boolean useAttributes) {
        MediaPlayer player = null;
        try {
            player = new MediaPlayer();
            if (useAttributes) {
                player.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build());
            } else {
                setLegacyStreamType(player);
            }
            player.setDataSource(file.getAbsolutePath());
            player.setLooping(loop);
            player.prepare();
            player.start();
            players[slot] = player;
            return true;
        } catch (Exception e) {
            if (player != null) {
                try {
                    player.reset();
                } catch (IllegalStateException ignored) {
                }
                player.release();
            }
            return false;
        }
    }

    @SuppressWarnings("deprecation")
    private static void setLegacyStreamType(MediaPlayer player) {
        player.setAudioStreamType(AudioManager.STREAM_MUSIC);
    }

    private void stopAll() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            stopSlot(i);
        }
    }

    private void stopSlot(int slot) {
        MediaPlayer player = players[slot];
        if (player != null) {
            try {
                player.stop();
            } catch (IllegalStateException ignored) {
            }
            try {
                player.reset();
            } catch (IllegalStateException ignored) {
            }
        }
        paused[slot] = false;
        if (tempFiles[slot] != null) {
            tempFiles[slot].delete();
            tempFiles[slot] = null;
        }
        releasePcm(slot);
    }

    private void releaseSlot(int slot) {
        MediaPlayer player = players[slot];
        if (player != null) {
            try {
                player.reset();
            } catch (IllegalStateException ignored) {
            }
            player.release();
            players[slot] = null;
        }
        paused[slot] = false;
        if (tempFiles[slot] != null) {
            tempFiles[slot].delete();
            tempFiles[slot] = null;
        }
        releasePcm(slot);
    }

    private int playPcm(int sampleRate, int slot, byte[] data, boolean loop) {
        releasePcm(slot);
        if (data.length < 2) {
            return -1;
        }
        // AudioTrack.setLoopPoints() only exists on API 23+.  API 22 (the
        // minimum supported version) must use a streaming writer instead.
        if (loop && Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return playPcmStreaming(sampleRate, slot, data, true);
        }

        AudioTrack track = null;
        try {
            int frames = data.length / 2;
            int minBuffer = AudioTrack.getMinBufferSize(sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
            int bufferSize = Math.max(minBuffer > 0 ? minBuffer : 4096, data.length);
            track = new AudioTrack(AudioManager.STREAM_MUSIC,
                    sampleRate, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, bufferSize, AudioTrack.MODE_STATIC);
            /*
             * A static AudioTrack reports STATE_NO_STATIC_DATA (2) until the
             * first write, not STATE_INITIALIZED.  Rejecting state 2 made all
             * decoded IMA ADPCM sounds fail before they were ever written.
             */
            int trackState = track.getState();
            if (trackState != AudioTrack.STATE_INITIALIZED
                    && trackState != AudioTrack.STATE_NO_STATIC_DATA) {
                track.release();
                return -1;
            }
            int written = track.write(data, 0, data.length);
            if (written < 0) {
                track.release();
                return -1;
            }
            if (loop) {
                track.setLoopPoints(0, frames, -1);
            }
            track.play();
            pcmTracks[slot] = track;
            pcmPaused[slot] = false;
            pcmLooping[slot] = false;
            return 0;
        } catch (Exception e) {
            if (track != null) {
                try {
                    track.release();
                } catch (Exception ignored) {
                }
            }
            if (loop) {
                // Some devices reject static loop points; stream the data
                // repeatedly instead of losing the sound.
                return playPcmStreaming(sampleRate, slot, data, true);
            }
            releasePcm(slot);
            return -1;
        }
    }

    private int playPcmStreaming(int sampleRate, int slot, byte[] data, boolean loop) {
        releasePcm(slot);
        if (data.length < 2) {
            return -1;
        }
        AudioTrack track = null;
        try {
            int minBuffer = AudioTrack.getMinBufferSize(sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
            int bufferSize = Math.max(minBuffer > 0 ? minBuffer : 4096, 4096);
            track = new AudioTrack(AudioManager.STREAM_MUSIC,
                    sampleRate, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, bufferSize, AudioTrack.MODE_STREAM);
            if (track.getState() != AudioTrack.STATE_INITIALIZED) {
                track.release();
                return -1;
            }

            final AudioTrack stream = track;
            final byte[] pcm = data;
            final int streamSlot = slot;
            pcmLooping[slot] = loop;
            pcmRunning[slot] = true;
            Thread writer = new Thread(new Runnable() {
                @Override
                public void run() {
                    int offset = 0;
                    while (pcmRunning[streamSlot]) {
                        int n = stream.write(pcm, offset, pcm.length - offset);
                        if (n <= 0) {
                            break;
                        }
                        offset += n;
                        if (offset >= pcm.length) {
                            offset = 0;
                            if (!pcmLooping[streamSlot]) {
                                break;
                            }
                        }
                    }
                }
            }, "mrpbox-pcm-" + slot);
            writer.setDaemon(true);
            stream.play();
            pcmTracks[slot] = stream;
            pcmThreads[slot] = writer;
            pcmPaused[slot] = false;
            writer.start();
            return 0;
        } catch (Exception e) {
            if (track != null) {
                try {
                    track.release();
                } catch (Exception ignored) {
                }
            }
            releasePcm(slot);
            return -1;
        }
    }

    private void releasePcm(int slot) {
        if (slot < 0 || slot >= SLOT_COUNT) {
            return;
        }
        pcmRunning[slot] = false;
        pcmLooping[slot] = false;
        Thread writer = pcmThreads[slot];
        pcmThreads[slot] = null;
        AudioTrack track = pcmTracks[slot];
        pcmTracks[slot] = null;
        if (track != null) {
            try {
                track.setVolume(0f);
            } catch (IllegalStateException ignored) {
            }
            try {
                track.pause();
            } catch (IllegalStateException ignored) {
            }
            try {
                track.flush();
            } catch (IllegalStateException ignored) {
            }
            try {
                track.stop();
            } catch (IllegalStateException ignored) {
            }
            track.release();
        }
        if (writer != null && writer != Thread.currentThread()) {
            try {
                writer.join(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        pcmPaused[slot] = false;
    }

    private static int slotFor(int type) {
        if (type < 0 || type >= SLOT_COUNT) {
            return 0;
        }
        return type;
    }

    // ------------------------------------------------------------------
    // IMA ADPCM WAV (format tag 0x11), used by the PvZ resource pack.
    // ------------------------------------------------------------------

    private static final int[] IMA_STEP_TABLE = {
            7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31,
            34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130,
            143, 157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449,
            494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411,
            1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327, 3660,
            4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493,
            10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350, 22385,
            24623, 27086, 29794, 32767
    };
    private static final int[] IMA_INDEX_TABLE = {
            -1, -1, -1, -1, 2, 4, 6, 8, -1, -1, -1, -1, 2, 4, 6, 8
    };

    private static int le16(byte[] d, int off) {
        return (d[off] & 0xFF) | ((d[off + 1] & 0xFF) << 8);
    }

    private static int le32(byte[] d, int off) {
        return (d[off] & 0xFF) | ((d[off + 1] & 0xFF) << 8)
                | ((d[off + 2] & 0xFF) << 16) | ((d[off + 3] & 0xFF) << 24);
    }

    private static int chunkId(byte[] d, int off) {
        return (d[off] & 0xFF) | ((d[off + 1] & 0xFF) << 8)
                | ((d[off + 2] & 0xFF) << 16) | ((d[off + 3] & 0xFF) << 24);
    }

    private static boolean isImaAdpcmWav(byte[] d) {
        if (d.length < 12 || d[0] != 'R' || d[1] != 'I' || d[2] != 'F' || d[3] != 'F'
                || d[8] != 'W' || d[9] != 'A' || d[10] != 'V' || d[11] != 'E') {
            return false;
        }
        int i = 12;
        while (i + 8 <= d.length) {
            int id = chunkId(d, i);
            int size = le32(d, i + 4);
            if (size < 0) {
                return false;
            }
            if (id == 0x20746d66) { // "fmt "
                return i + 24 <= d.length && le16(d, i + 8) == 0x11;
            }
            i += 8 + size + (size & 1);
        }
        return false;
    }

    private static short[] decodeImaAdpcm(byte[] d, int dataOff, int dataLen,
                                          int blockAlign, int factSamples) {
        int samplesPerBlock = (blockAlign - 4) * 2 + 1;
        int blocks = dataLen / blockAlign;
        int total = blocks * samplesPerBlock;
        if (factSamples > 0 && factSamples < total) {
            total = factSamples;
        }
        short[] out = new short[total];
        int o = 0;
        for (int b = 0; b < blocks && o < total; b++) {
            int bo = dataOff + b * blockAlign;
            int predictor = (short) le16(d, bo);
            int stepIndex = d[bo + 2] & 0xFF;
            if (stepIndex > 88) {
                stepIndex = 88;
            }
            out[o++] = (short) predictor;
            int p = bo + 4;
            int end = bo + blockAlign;
            while (p + 4 <= end && o < total) {
                for (int k = 0; k < 4 && o < total; k++) {
                    int v = d[p + k] & 0xFF;
                    for (int half = 0; half < 2 && o < total; half++) {
                        int nibble = (half == 0) ? (v & 0x0F) : (v >> 4);
                        int step = IMA_STEP_TABLE[stepIndex];
                        int diff = step >> 3;
                        if ((nibble & 1) != 0) diff += step >> 2;
                        if ((nibble & 2) != 0) diff += step >> 1;
                        if ((nibble & 4) != 0) diff += step;
                        if ((nibble & 8) != 0) {
                            predictor -= diff;
                        } else {
                            predictor += diff;
                        }
                        if (predictor > 32767) predictor = 32767;
                        else if (predictor < -32768) predictor = -32768;
                        stepIndex += IMA_INDEX_TABLE[nibble];
                        if (stepIndex < 0) stepIndex = 0;
                        else if (stepIndex > 88) stepIndex = 88;
                        out[o++] = (short) predictor;
                    }
                }
                p += 4;
            }
        }
        return out;
    }

    private int playImaAdpcm(int slot, byte[] d, boolean loop) {
        int fmtTag = 0, channels = 0, rate = 0, blockAlign = 0;
        int dataOff = -1, dataLen = 0, factSamples = -1;
        int i = 12;
        while (i + 8 <= d.length) {
            int id = chunkId(d, i);
            int size = le32(d, i + 4);
            if (size < 0) {
                break;
            }
            int body = i + 8;
            if (id == 0x20746d66 && body + 16 <= d.length) { // "fmt "
                fmtTag = le16(d, body);
                channels = le16(d, body + 2);
                rate = le32(d, body + 4);
                blockAlign = le16(d, body + 12);
            } else if (id == 0x61746164) { // "data"
                dataOff = body;
                dataLen = Math.min(size, d.length - body);
            } else if (id == 0x74636166 && size >= 4) { // "fact"
                factSamples = le32(d, body);
            }
            i = body + size + (size & 1);
        }
        if (fmtTag != 0x11 || channels != 1 || rate <= 0
                || blockAlign < 4 || dataOff < 0 || dataLen <= 0) {
            return -1;
        }
        short[] pcm = decodeImaAdpcm(d, dataOff, dataLen, blockAlign, factSamples);
        if (pcm.length == 0) {
            return -1;
        }
        /*
         * The game mixes quiet IMA effects under full-volume background
         * music.  Give the effect slot a modest gain so clicks/plants are
         * audible over the music instead of sounding like the previous cue.
         */
        if (slot == 0) {
            for (int k = 0; k < pcm.length; k++) {
                int v = pcm[k] * 2;
                if (v > 32767) v = 32767;
                else if (v < -32768) v = -32768;
                pcm[k] = (short) v;
            }
        }
        byte[] bytes = new byte[pcm.length * 2];
        for (int k = 0; k < pcm.length; k++) {
            bytes[k * 2] = (byte) (pcm[k] & 0xFF);
            bytes[k * 2 + 1] = (byte) ((pcm[k] >> 8) & 0xFF);
        }
        return playPcm(rate, slot, bytes, loop);
    }

    private static String detectFormat(int type, byte[] d) {
        int n = d.length;
        if (n >= 4 && d[0] == 'M' && d[1] == 'T' && d[2] == 'h' && d[3] == 'd') {
            return "mid";
        }
        if (n >= 4 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F') {
            return "wav";
        }
        if (n >= 3 && d[0] == 'I' && d[1] == 'D' && d[2] == '3') {
            return "mp3";
        }
        if (n >= 2 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xE0) == 0xE0) {
            return "mp3";
        }
        if (n >= 8 && d[4] == 'f' && d[5] == 't' && d[6] == 'y' && d[7] == 'p') {
            return "m4a";
        }
        if (n >= 5 && d[0] == '#' && d[1] == '!' && d[2] == 'A' && d[3] == 'M' && d[4] == 'R') {
            return "amr";
        }
        if (n >= 4 && d[0] == 'f' && d[1] == 'L' && d[2] == 'a' && d[3] == 'C') {
            return "flac";
        }

        // MRP SDK 3 has PCM at 3, older SDKs at 4.  Raw PCM has no header.
        if ((type == 3 || type == 4) && (n & 1) == 0) {
            return "pcm";
        }
        if (type == 0) {
            return "mid";
        }
        if (type == 1) {
            return "wav";
        }
        if (type == 2) {
            return "mp3";
        }
        if (type == 4) {
            return "m4a";
        }
        if (type == 5 || type == 6) {
            return "amr";
        }
        return "mp3";
    }

    private static String extensionFor(String format) {
        if ("mid".equals(format)) {
            return "mid";
        }
        if ("wav".equals(format)) {
            return "wav";
        }
        if ("mp3".equals(format)) {
            return "mp3";
        }
        if ("m4a".equals(format)) {
            return "m4a";
        }
        if ("amr".equals(format)) {
            return "amr";
        }
        if ("flac".equals(format)) {
            return "flac";
        }
        return "bin";
    }
}
