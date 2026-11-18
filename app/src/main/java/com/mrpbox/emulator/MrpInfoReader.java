package com.mrpbox.emulator;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the MRP header directly.  The offsets below are the same ones used by
 * mrpoid2018's MrpUtils, so the parser works with the classic Mythroad SDK
 * files as well as newer MRP packages.
 */
public final class MrpInfoReader {
    private static final Charset GB18030 = Charset.forName("GB18030");
    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final Pattern AUTHOR_PATTERN = Pattern.compile(
            "(?:作者|author)\\s*[:：]\\s*([^\\s,，。;；]{1,24})",
            Pattern.CASE_INSENSITIVE);

    private MrpInfoReader() {
    }

    public static MrpInfo read(File file) {
        MrpInfo info = new MrpInfo();
        if (file == null) {
            return info;
        }
        info.path = file.getAbsolutePath();
        info.fileName = file.getName();
        info.size = file.length();
        info.modified = file.lastModified();
        info.available = file.isFile();

        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(file, "r");
            long length = raf.length();
            if (length >= 4) {
                byte[] magic = new byte[4];
                raf.seek(0);
                raf.readFully(magic);
                info.valid = magic[0] == 'M' && magic[1] == 'R'
                        && magic[2] == 'P' && magic[3] == 'G';
            }
            int width = readIntLE(raf, 12, 0);
            if (width >= 120 && width <= 2048) {
                info.screenWidth = width;
            }
            info.screenHeight = 320;
            info.headerName = readString(raf, 16, 12);
            info.name = readString(raf, 28, 22);
            info.appId = readIntLE(raf, 68, 0);
            info.version = readIntLE(raf, 72, 0);
            info.vendor = readString(raf, 88, 38);
            info.detail = readString(raf, 128, 60);
            info.author = extractAuthor(info.detail);

            if (info.name.length() == 0) {
                String header = MrpInfo.stripExtension(info.headerName);
                if (header.length() > 0) {
                    info.name = header;
                }
            }
        } catch (Exception ignored) {
            // A malformed or truncated file still appears in the library with
            // the best information available from its file name.
        } finally {
            if (raf != null) {
                try {
                    raf.close();
                } catch (Exception ignored) {
                }
            }
        }

        if (info.name == null || info.name.trim().length() == 0) {
            info.name = MrpInfo.stripExtension(info.fileName);
        }
        return info;
    }

    private static int readIntLE(RandomAccessFile raf, int offset, int fallback) {
        try {
            if (raf.length() < offset + 4L) {
                return fallback;
            }
            raf.seek(offset);
            int b0 = raf.read();
            int b1 = raf.read();
            int b2 = raf.read();
            int b3 = raf.read();
            if (b0 < 0 || b1 < 0 || b2 < 0 || b3 < 0) {
                return fallback;
            }
            return (b0 & 0xFF) | ((b1 & 0xFF) << 8)
                    | ((b2 & 0xFF) << 16) | ((b3 & 0xFF) << 24);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private static String readString(RandomAccessFile raf, int offset, int maxLength) {
        try {
            long length = raf.length();
            if (length <= offset) {
                return "";
            }
            int count = (int) Math.min(maxLength, length - offset);
            if (count <= 0) {
                return "";
            }
            byte[] buffer = new byte[count];
            raf.seek(offset);
            int read = raf.read(buffer);
            if (read <= 0) {
                return "";
            }
            if (read < buffer.length) {
                byte[] smaller = new byte[read];
                System.arraycopy(buffer, 0, smaller, 0, read);
                buffer = smaller;
            }
            return decodeField(buffer);
        } catch (Exception ignored) {
            return "";
        }
    }

    private static String decodeField(byte[] buffer) {
        int end = 0;
        while (end < buffer.length && buffer[end] != 0) {
            end++;
        }
        if (end == 0) {
            return "";
        }
        byte[] bytes = new byte[end];
        System.arraycopy(buffer, 0, bytes, 0, end);

        String value = new String(bytes, GB18030);
        if (value.indexOf('\uFFFD') >= 0) {
            try {
                String utf8 = new String(bytes, UTF8);
                if (utf8.indexOf('\uFFFD') < 0) {
                    value = utf8;
                }
            } catch (Exception ignored) {
            }
        }
        StringBuilder cleaned = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c >= 0x20 || c == '\n' || c == '\t') {
                cleaned.append(c);
            }
        }
        return cleaned.toString().trim();
    }

    private static String extractAuthor(String detail) {
        if (detail == null || detail.length() == 0) {
            return "";
        }
        Matcher matcher = AUTHOR_PATTERN.matcher(detail);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return "";
    }
}
