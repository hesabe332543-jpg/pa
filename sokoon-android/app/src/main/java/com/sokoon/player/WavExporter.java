package com.sokoon.player;

import android.Manifest;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public final class WavExporter {
    public interface ProgressListener { void onProgress(int percent); }
    private static final int EXPORT_SAMPLE_RATE = 22050;
    private static final int CHANNELS = 2;
    private static final int BITS = 16;
    private static final int BLOCK_FRAMES = AudioEngine.RENDER_BLOCK_FRAMES;

    private WavExporter() {}

    public static String exportToMusic(Context context, ScoreParser.Score score,
                                       String requestedName, float masterVolume,
                                       ProgressListener progress) throws Exception {
        String name = safeName(requestedName);
        int sampleRate = EXPORT_SAMPLE_RATE;
        boolean hasEffects = false;
        for (ScoreParser.Event event : score.events) {
            if (event.reverbSend > 0f || event.delaySend > 0f) {
                hasEffects = true;
                break;
            }
        }
        double effectTailSeconds = hasEffects ? 0.36 : 0.0;
        double exportDurationSeconds = score.durationSeconds + effectTailSeconds;
        long frames = (long)Math.ceil(exportDurationSeconds * sampleRate);
        long dataBytes = frames * CHANNELS * (BITS / 8);
        if (dataBytes > 180L * 1024L * 1024L)
            throw new IllegalArgumentException("ملف WAV المتوقع كبير جدًا. قصّر المقطوعة لتقليل الحجم.");

        if (Build.VERSION.SDK_INT >= 29)
            return saveWithMediaStore(context, score, name, masterVolume, progress,
                dataBytes, sampleRate, frames, exportDurationSeconds);

        if (Build.VERSION.SDK_INT >= 23 &&
            context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED)
            throw new SecurityException("يلزم إذن التخزين لحفظ الموسيقى على Android 9 والأقدم.");

        File folder = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "Sokoon");
        if (!folder.exists() && !folder.mkdirs())
            throw new IllegalStateException("تعذر إنشاء Music/Sokoon.");

        File file = uniqueFile(folder, name);
        try (OutputStream output = new BufferedOutputStream(new FileOutputStream(file), 65536)) {
            renderWav(output, score, masterVolume, progress, frames, dataBytes, sampleRate);
        } catch (Exception e) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
            throw e;
        }
        MediaScannerConnection.scanFile(context, new String[]{file.getAbsolutePath()},
            new String[]{"audio/wav"}, null);
        return "تم الحفظ في Music/Sokoon/" + file.getName();
    }

    private static String saveWithMediaStore(Context context, ScoreParser.Score score,
                                             String name, float volume, ProgressListener progress,
                                             long dataBytes, int sampleRate, long totalFrames,
                                             double exportDurationSeconds) throws Exception {
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, name + ".wav");
        values.put(MediaStore.MediaColumns.MIME_TYPE, "audio/wav");
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/Sokoon");
        values.put(MediaStore.MediaColumns.IS_PENDING, 1);
        values.put(MediaStore.Audio.Media.TITLE, name);
        values.put(MediaStore.Audio.Media.ARTIST, "Sokoon");
        values.put(MediaStore.Audio.Media.ALBUM, "مقطوعات سكون");
        values.put(MediaStore.Audio.Media.IS_MUSIC, 1);
        values.put(MediaStore.Audio.Media.DURATION, Math.round(exportDurationSeconds * 1000.0));

        Uri uri = context.getContentResolver().insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) throw new IllegalStateException("تعذر إنشاء ملف في مكتبة الموسيقى.");
        try {
            OutputStream raw = context.getContentResolver().openOutputStream(uri, "w");
            if (raw == null) throw new IllegalStateException("تعذر فتح ملف الصوت للكتابة.");
            try (OutputStream output = new BufferedOutputStream(raw, 65536)) {
                renderWav(output, score, volume, progress,
                    totalFrames, dataBytes, sampleRate);
            }
            ContentValues done = new ContentValues();
            done.put(MediaStore.MediaColumns.IS_PENDING, 0);
            context.getContentResolver().update(uri, done, null, null);
            return "تم الحفظ مباشرة في Music/Sokoon/" + name + ".wav";
        } catch (Exception e) {
            try { context.getContentResolver().delete(uri, null, null); } catch (Exception ignored) {}
            throw e;
        }
    }

    private static void renderWav(OutputStream output, ScoreParser.Score score,
                                  float volume, ProgressListener progress, long totalFrames,
                                  long dataBytes, int sampleRate) throws Exception {
        writeHeader(output, dataBytes, sampleRate);
        AudioEngine.Mixer mixer = new AudioEngine.Mixer(score, sampleRate);
        short[] pcm = new short[BLOCK_FRAMES * CHANNELS];
        ByteBuffer bytes = ByteBuffer.allocate(BLOCK_FRAMES * CHANNELS * 2)
            .order(ByteOrder.LITTLE_ENDIAN);
        long writtenFrames = 0;

        while (writtenFrames < totalFrames) {
            int blockFrames = (int)Math.min(BLOCK_FRAMES, totalFrames - writtenFrames);
            mixer.render(pcm, blockFrames, volume);
            bytes.clear();
            for (int i = 0; i < blockFrames * CHANNELS; i++) bytes.putShort(pcm[i]);
            output.write(bytes.array(), 0, bytes.position());
            writtenFrames += blockFrames;

            if (progress != null && writtenFrames % (BLOCK_FRAMES * 24L) < BLOCK_FRAMES)
                progress.onProgress((int)Math.min(99, writtenFrames * 100L / Math.max(1L, totalFrames)));
        }

        output.flush();
        if (progress != null) progress.onProgress(100);
    }

    private static void writeHeader(OutputStream out, long dataSize, int sampleRate) throws Exception {
        writeAscii(out, "RIFF");
        writeIntLE(out, (int)(36L + dataSize));
        writeAscii(out, "WAVE");
        writeAscii(out, "fmt ");
        writeIntLE(out, 16);
        writeShortLE(out, 1);
        writeShortLE(out, CHANNELS);
        writeIntLE(out, sampleRate);
        writeIntLE(out, sampleRate * CHANNELS * BITS / 8);
        writeShortLE(out, CHANNELS * BITS / 8);
        writeShortLE(out, BITS);
        writeAscii(out, "data");
        writeIntLE(out, (int)dataSize);
    }

    private static void writeAscii(OutputStream out, String value) throws Exception {
        out.write(value.getBytes("US-ASCII"));
    }
    private static void writeIntLE(OutputStream out, int value) throws Exception {
        out.write(value & 255); out.write((value >>> 8) & 255);
        out.write((value >>> 16) & 255); out.write((value >>> 24) & 255);
    }
    private static void writeShortLE(OutputStream out, int value) throws Exception {
        out.write(value & 255); out.write((value >>> 8) & 255);
    }
    private static String safeName(String value) {
        String name = value == null ? "" : value.trim();
        StringBuilder clean = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char ch = name.charAt(i);
            clean.append((ch < 32 || ch == '/' || ch == '\\' || ch == ':' ||
                ch == '*' || ch == '?' || ch == '"' || ch == '<' || ch == '>' || ch == '|') ? ' ' : ch);
        }
        name = clean.toString().trim();
        if (name.isEmpty()) name = "مقطوعة سكون";
        return name.length() > 70 ? name.substring(0, 70) : name;
    }
    private static File uniqueFile(File folder, String name) {
        File file = new File(folder, name + ".wav");
        int i = 2;
        while (file.exists()) file = new File(folder, name + " (" + i++ + ").wav");
        return file;
    }
}
