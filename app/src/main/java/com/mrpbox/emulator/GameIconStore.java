package com.mrpbox.emulator;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.LruCache;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.zip.GZIPInputStream;

/**
 * Resolves real game icons:
 *   - JAR games use the icon.png extracted by the J2ME installer.
 *   - MRP games use an embedded "icon" image when the package has one.
 *   - Otherwise the first rendered game frame is captured and used.
 * When none of these exist the generated letter icon is used as a fallback.
 */
public final class GameIconStore {
    private static final String ICON_DIR = "game_icons";
    private static final String SHOT_DIR = "game_shots";
    private static final String NONE_SUFFIX = ".none";

    private static final LruCache<String, Bitmap> CACHE =
            new LruCache<String, Bitmap>(12 * 1024 * 1024) {
                @Override
                protected int sizeOf(String key, Bitmap value) {
                    return value.getByteCount();
                }
            };

    private GameIconStore() {
    }

    // ------------------------------------------------------------------
    // MRP / JAR resolution
    // ------------------------------------------------------------------

    public static void resolveJarIcon(MrpInfo info, File appDir) {
        if (info == null || appDir == null) {
            return;
        }
        File icon = new File(appDir, "icon.png");
        if (icon.isFile() && icon.length() > 0) {
            info.iconPath = icon.getAbsolutePath();
        }
    }

    public static void resolveMrpIcon(Context context, MrpInfo info) {
        if (context == null || info == null || info.j2me || info.path == null) {
            return;
        }
        File source = new File(info.path);
        String key = cacheKey(info.path, source.length(), source.lastModified());
        File shot = new File(shotDir(context), key + ".png");
        File embedded = new File(iconDir(context), key + ".png");
        if (embedded.isFile() && embedded.length() > 0) {
            info.iconPath = embedded.getAbsolutePath();
            return;
        }
        if (shot.isFile() && shot.length() > 0) {
            info.iconPath = shot.getAbsolutePath();
            return;
        }
        File none = new File(iconDir(context), key + NONE_SUFFIX);
        if (none.isFile()) {
            return;
        }
        Bitmap bitmap = extractEmbeddedIcon(source, info.screenWidth, info.screenHeight);
        if (bitmap != null && savePng(bitmap, embedded)) {
            bitmap.recycle();
            info.iconPath = embedded.getAbsolutePath();
        } else {
            if (bitmap != null) {
                bitmap.recycle();
            }
            writeMarker(none);
        }
    }

    public static boolean hasScreenshotIcon(Context context, String gamePath) {
        if (context == null || gamePath == null) {
            return false;
        }
        File source = new File(gamePath);
        String key = cacheKey(gamePath, source.length(), source.lastModified());
        File shot = new File(shotDir(context), key + ".png");
        return shot.isFile() && shot.length() > 0;
    }

    /** Saves a rendered frame as the game icon. Returns true when saved. */
    public static boolean saveScreenshotIcon(Context context, String gamePath, Bitmap screenshot) {
        if (context == null || gamePath == null || screenshot == null
                || screenshot.getWidth() < 16 || screenshot.getHeight() < 16) {
            return false;
        }
        if (!isUsefulFrame(screenshot)) {
            return false;
        }
        File source = new File(gamePath);
        String key = cacheKey(gamePath, source.length(), source.lastModified());
        File shot = new File(shotDir(context), key + ".png");
        float newScore = frameScore(screenshot);
        if (shot.isFile() && shot.length() > 0) {
            Bitmap old = decodeSmall(shot.getAbsolutePath());
            if (old != null) {
                float oldScore = frameScore(old);
                old.recycle();
                // Keep the existing icon unless the new frame is clearly
                // richer (e.g. replace a near-black splash/loading screen).
                if (newScore < oldScore + 0.08f) {
                    return false;
                }
            }
        }
        boolean saved = savePng(screenshot, shot);
        if (saved) {
            CACHE.evictAll();
        }
        return saved;
    }

    // ------------------------------------------------------------------
    // Loading
    // ------------------------------------------------------------------

    public static Bitmap loadIcon(Context context, MrpInfo info, int sizePx) {
        int size = Math.max(24, sizePx);
        String path = info == null ? null : info.iconPath;
        if (path != null) {
            String key = path + "#" + size;
            Bitmap cached = CACHE.get(key);
            if (cached != null) {
                return cached;
            }
            Bitmap bitmap = loadSquareIcon(path, size);
            if (bitmap != null) {
                CACHE.put(key, bitmap);
                return bitmap;
            }
        }
        return IconFactory.getIcon(info == null ? "" : info.displayName(), size);
    }

    private static Bitmap loadSquareIcon(String path, int size) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= size
                    && bounds.outHeight / (sample * 2) >= size) {
                sample *= 2;
            }
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            Bitmap source = BitmapFactory.decodeFile(path, options);
            if (source == null) {
                return null;
            }
            Bitmap square = cropSquare(source);
            if (square != source) {
                source.recycle();
            }
            Bitmap rounded = roundCorners(square, size);
            if (rounded != square) {
                square.recycle();
            }
            return rounded;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Bitmap cropSquare(Bitmap source) {
        int w = source.getWidth();
        int h = source.getHeight();
        if (w <= 0 || h <= 0) {
            return source;
        }
        // Screenshots often contain black letterbox bars; crop to the actual
        // picture first so the icon shows the game, not the empty border.
        int left = 0;
        int top = 0;
        int right = w;
        int bottom = h;
        if (w * h > 4096) {
            int step = Math.max(1, Math.min(w, h) / 96);
            int minX = w;
            int minY = h;
            int maxX = -1;
            int maxY = -1;
            for (int y = 0; y < h; y += step) {
                for (int x = 0; x < w; x += step) {
                    int color = source.getPixel(x, y);
                    int r = Color.red(color);
                    int g = Color.green(color);
                    int b = Color.blue(color);
                    if (r + g + b > 36) {
                        if (x < minX) minX = x;
                        if (y < minY) minY = y;
                        if (x > maxX) maxX = x;
                        if (y > maxY) maxY = y;
                    }
                }
            }
            if (maxX > minX && maxY > minY) {
                int cw = maxX - minX + step;
                int ch = maxY - minY + step;
                if (cw < w * 0.98f || ch < h * 0.98f) {
                    left = Math.max(0, minX);
                    top = Math.max(0, minY);
                    right = Math.min(w, maxX + step);
                    bottom = Math.min(h, maxY + step);
                }
            }
        }
        int cw = right - left;
        int ch = bottom - top;
        int side = Math.min(cw, ch);
        if (side <= 0) {
            side = Math.min(w, h);
            left = (w - side) / 2;
            top = (h - side) / 2;
        } else {
            left += (cw - side) / 2;
            top += (ch - side) / 2;
        }
        return Bitmap.createBitmap(source, left, top, side, side);
    }

    private static Bitmap roundCorners(Bitmap source, int size) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        RectF rect = new RectF(0, 0, size, size);
        Path path = new Path();
        path.addRoundRect(rect, size * 0.22f, size * 0.22f, Path.Direction.CW);
        canvas.clipPath(path);
        canvas.drawBitmap(source, new Rect(0, 0, source.getWidth(), source.getHeight()),
                rect, paint);
        return out;
    }

    private static boolean isUsefulFrame(Bitmap bitmap) {
        return frameScore(bitmap) >= 0.03f;
    }

    /** Rough "richness" of a frame: non-dark pixels plus used colour buckets. */
    private static float frameScore(Bitmap bitmap) {
        try {
            int stepX = Math.max(1, bitmap.getWidth() / 24);
            int stepY = Math.max(1, bitmap.getHeight() / 24);
            int total = 0;
            int lit = 0;
            boolean[] buckets = new boolean[64];
            for (int y = 0; y < bitmap.getHeight(); y += stepY) {
                for (int x = 0; x < bitmap.getWidth(); x += stepX) {
                    int c = bitmap.getPixel(x, y);
                    int r = Color.red(c);
                    int g = Color.green(c);
                    int b = Color.blue(c);
                    if (r + g + b > 72) {
                        lit++;
                    }
                    buckets[((r >> 6) << 4) | ((g >> 6) << 2) | (b >> 6)] = true;
                    total++;
                }
            }
            if (total == 0) {
                return 0f;
            }
            int used = 0;
            for (boolean bucket : buckets) {
                if (bucket) {
                    used++;
                }
            }
            return (lit / (float) total) * 0.75f + (used / 64f) * 0.25f;
        } catch (Throwable ignored) {
            return 0f;
        }
    }

    private static Bitmap decodeSmall(String path) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            int sample = 1;
            while (bounds.outWidth / (sample * 2) > 96
                    || bounds.outHeight / (sample * 2) > 96) {
                sample *= 2;
            }
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            return BitmapFactory.decodeFile(path, options);
        } catch (Throwable ignored) {
            return null;
        }
    }

    // ------------------------------------------------------------------
    // Embedded MRP image extraction
    // ------------------------------------------------------------------

    private static final class Entry {
        final String name;
        final long position;
        final int length;
        int score;

        Entry(String name, long position, int length) {
            this.name = name;
            this.position = position;
            this.length = length;
        }
    }

    private static Bitmap extractEmbeddedIcon(File file, int widthHint, int heightHint) {
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(file, "r");
            byte[] magic = new byte[4];
            raf.readFully(magic);
            if (magic[0] != 'M' || magic[1] != 'R' || magic[2] != 'P' || magic[3] != 'G') {
                return null;
            }
            long fileStart = readInt(raf, 4) + 8L;
            long headerSize = readInt(raf, 12);
            if (fileStart <= headerSize || fileStart > raf.length()) {
                return null;
            }
            List<Entry> entries = new ArrayList<Entry>();
            long pos = headerSize;
            while (pos < fileStart && pos + 12 < raf.length()) {
                int nameLen = readInt(raf, pos);
                pos += 4;
                if (nameLen <= 0 || nameLen > 512 || pos + nameLen + 12 > fileStart) {
                    break;
                }
                byte[] nameBytes = new byte[nameLen];
                raf.seek(pos);
                raf.readFully(nameBytes);
                pos += nameLen;
                String name = new String(nameBytes, "GB18030").trim();
                long dataPos = readInt(raf, pos);
                int dataLen = readInt(raf, pos + 4);
                pos += 12;
                int score = scoreIconName(name);
                if (score > 0 && dataLen > 0 && dataLen < 4 * 1024 * 1024) {
                    entries.add(new Entry(name, dataPos, dataLen));
                    entries.get(entries.size() - 1).score = score;
                }
            }
            if (entries.isEmpty()) {
                return null;
            }
            Collections.sort(entries, new Comparator<Entry>() {
                @Override
                public int compare(Entry a, Entry b) {
                    return b.score - a.score;
                }
            });
            for (Entry entry : entries) {
                if (entry.position < 0 || entry.position + entry.length > raf.length()) {
                    continue;
                }
                byte[] bytes = new byte[entry.length];
                raf.seek(entry.position);
                raf.readFully(bytes);
                Bitmap bitmap = decodeImage(bytes, entry.name, widthHint, heightHint);
                if (bitmap != null && bitmap.getWidth() >= 16 && bitmap.getHeight() >= 16) {
                    float ratio = bitmap.getWidth() / (float) bitmap.getHeight();
                    if (ratio >= 0.35f && ratio <= 2.85f) {
                        return bitmap;
                    }
                }
                if (bitmap != null) {
                    bitmap.recycle();
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (raf != null) {
                try {
                    raf.close();
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    private static int scoreIconName(String name) {
        if (name == null || name.length() == 0) {
            return 0;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        if (!(lower.endsWith(".png") || lower.endsWith(".bmp") || lower.endsWith(".gif")
                || lower.endsWith(".jpg") || lower.endsWith(".jpeg")
                || lower.endsWith(".b16"))) {
            return 0;
        }
        if (lower.contains("tabicon") || lower.contains("menuicon")
                || lower.contains("gunicon") || lower.contains("specicon")
                || lower.contains("bkmkicon") || lower.contains("txzoneicon")
                || lower.contains("button") || lower.contains("mark")) {
            return 0;
        }
        int score = 0;
        String base = lower;
        int slash = Math.max(base.lastIndexOf('/'), base.lastIndexOf('\\'));
        if (slash >= 0) {
            base = base.substring(slash + 1);
        }
        if (base.startsWith("icon") || base.startsWith("appicon")
                || base.startsWith("gameicon")) {
            score = 100;
        } else if (base.contains("icon")) {
            score = 70;
        } else if (base.startsWith("cover") || base.contains("splash")) {
            score = 60;
        } else if (base.startsWith("title")) {
            score = 50;
        }
        return score;
    }

    private static Bitmap decodeImage(byte[] bytes, String name, int widthHint, int heightHint) {
        if (bytes == null || bytes.length < 4) {
            return null;
        }
        byte[] data = bytes;
        if ((bytes[0] & 0xFF) == 0x1F && (bytes[1] & 0xFF) == 0x8B) {
            try {
                data = gunzip(bytes);
            } catch (Throwable ignored) {
                return null;
            }
        }
        if (data.length >= 4 && data[0] == 'A' && data[1] == 'S'
                && data[2] == 'B' && data[3] == 'M') {
            return decodeB16(data);
        }
        try {
            Bitmap bitmap = BitmapFactory.decodeByteArray(data, 0, data.length);
            if (bitmap != null) {
                return bitmap;
            }
        } catch (Throwable ignored) {
        }
        // Many MRP packs store .bmp files as headerless 16-bit RGB565 data.
        String lower = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".bmp")) {
            return decodeRaw565(data, widthHint, heightHint);
        }
        return null;
    }

    private static Bitmap decodeRaw565(byte[] data, int widthHint, int heightHint) {
        if (data.length < 2 || (data.length & 1) != 0) {
            return null;
        }
        int pixels = data.length / 2;
        int width = 0;
        int height = 0;
        int side = (int) Math.round(Math.sqrt(pixels));
        if (side > 0 && side * side == pixels && side >= 16) {
            width = side;
            height = side;
        } else if (widthHint > 0 && heightHint > 0
                && widthHint * heightHint == pixels) {
            width = widthHint;
            height = heightHint;
        } else {
            for (int w = 16; w <= 512 && w * 8 <= pixels; w++) {
                if (pixels % w != 0) {
                    continue;
                }
                int h = pixels / w;
                if (h < 16 || h > 1024) {
                    continue;
                }
                float ratio = w / (float) h;
                if (ratio < 0.55f || ratio > 1.8f) {
                    continue;
                }
                width = w;
                height = h;
                break;
            }
        }
        if (width <= 0 || height <= 0 || width * height != pixels) {
            return null;
        }
        int[] colors = new int[pixels];
        int offset = 0;
        for (int i = 0; i < pixels; i++) {
            int value = (data[offset] & 0xFF) | ((data[offset + 1] & 0xFF) << 8);
            offset += 2;
            int r = ((value >> 11) & 0x1F) * 255 / 31;
            int g = ((value >> 5) & 0x3F) * 255 / 63;
            int b = (value & 0x1F) * 255 / 31;
            colors[i] = 0xFF000000 | (r << 16) | (g << 8) | b;
        }
        return Bitmap.createBitmap(colors, width, height, Bitmap.Config.ARGB_8888);
    }

    private static byte[] gunzip(byte[] bytes) throws IOException {
        InputStream in = new GZIPInputStream(new java.io.ByteArrayInputStream(bytes));
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(1024, bytes.length * 4));
        byte[] buffer = new byte[8192];
        int read;
        try {
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
        } finally {
            in.close();
        }
        return out.toByteArray();
    }

    private static Bitmap decodeB16(byte[] data) {
        try {
            if (data.length < 20) {
                return null;
            }
            int bpp = (data[4] & 0xFF) | ((data[5] & 0xFF) << 8);
            int width = (data[6] & 0xFF) | ((data[7] & 0xFF) << 8);
            int height = (data[8] & 0xFF) | ((data[9] & 0xFF) << 8);
            if (bpp != 16 || width < 8 || height < 8 || width > 1024 || height > 1024) {
                return null;
            }
            int needed = width * height * 2;
            if (data.length < needed + 20) {
                return null;
            }
            int[] pixels = new int[width * height];
            int offset = 20;
            for (int i = 0; i < pixels.length; i++) {
                int value = (data[offset] & 0xFF) | ((data[offset + 1] & 0xFF) << 8);
                offset += 2;
                int r = ((value >> 11) & 0x1F) * 255 / 31;
                int g = ((value >> 5) & 0x3F) * 255 / 63;
                int b = (value & 0x1F) * 255 / 31;
                pixels[i] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
            return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int readInt(RandomAccessFile raf, long offset) throws IOException {
        if (offset + 4 > raf.length()) {
            return 0;
        }
        raf.seek(offset);
        int b0 = raf.read();
        int b1 = raf.read();
        int b2 = raf.read();
        int b3 = raf.read();
        if (b0 < 0 || b1 < 0 || b2 < 0 || b3 < 0) {
            return 0;
        }
        return (b0 & 0xFF) | ((b1 & 0xFF) << 8) | ((b2 & 0xFF) << 16) | ((b3 & 0xFF) << 24);
    }

    // ------------------------------------------------------------------
    // Files
    // ------------------------------------------------------------------

    private static File iconDir(Context context) {
        File dir = new File(context.getFilesDir(), ICON_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    private static File shotDir(Context context) {
        File dir = new File(context.getFilesDir(), SHOT_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    private static boolean savePng(Bitmap bitmap, File target) {
        FileOutputStream out = null;
        try {
            File parent = target.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                return false;
            }
            out = new FileOutputStream(target);
            return bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static void writeMarker(File file) {
        try {
            File parent = file.getParentFile();
            if (parent != null) {
                parent.mkdirs();
            }
            new FileOutputStream(file).close();
        } catch (Throwable ignored) {
        }
    }

    private static String cacheKey(String path, long size, long modified) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            String value = path + "|" + size + "|" + modified;
            byte[] hash = digest.digest(value.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (Throwable ignored) {
            return Integer.toHexString((path + size + modified).hashCode());
        }
    }
}
