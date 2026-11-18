package com.mrpbox.emulator;

import java.io.File;
import java.io.RandomAccessFile;

/**
 * Validates that a selected resource pack is a plain (unencrypted) ZIP.
 *
 * <p>The central directory is inspected because {@link java.util.zip.ZipInputStream}
 * does not reject password-protected entries.  The general-purpose flag of
 * every entry is checked; bit 0 means the entry is encrypted.</p>
 */
public final class ZipValidator {
    public enum Result {
        OK,
        NOT_ZIP,
        ENCRYPTED,
        EMPTY
    }

    private static final int EOCD_SIG = 0x06054b50;
    private static final int CENTRAL_SIG = 0x02014b50;

    private ZipValidator() {
    }

    public static Result validate(File file) {
        if (file == null || !file.isFile() || file.length() < 22) {
            return Result.NOT_ZIP;
        }
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(file, "r");
            long length = raf.length();
            int tail = (int) Math.min(length, 65557);
            byte[] buffer = new byte[tail];
            raf.seek(length - tail);
            raf.readFully(buffer);
            int eocd = -1;
            for (int i = tail - 22; i >= 0; i--) {
                if (le32(buffer, i) == EOCD_SIG) {
                    eocd = i;
                    break;
                }
            }
            if (eocd < 0) {
                return Result.NOT_ZIP;
            }
            int entries = le16(buffer, eocd + 10);
            long centralSize = le32u(buffer, eocd + 12);
            long centralOffset = le32u(buffer, eocd + 16);
            if (entries == 0) {
                return Result.EMPTY;
            }
            if (centralOffset <= 0 || centralOffset + centralSize > length) {
                return Result.NOT_ZIP;
            }
            long pos = centralOffset;
            for (int i = 0; i < entries; i++) {
                raf.seek(pos);
                byte[] header = new byte[46];
                if (raf.read(header) != header.length) {
                    return Result.NOT_ZIP;
                }
                if (le32(header, 0) != CENTRAL_SIG) {
                    return Result.NOT_ZIP;
                }
                int flags = le16(header, 8);
                if ((flags & 1) != 0) {
                    return Result.ENCRYPTED;
                }
                int nameLen = le16(header, 28);
                int extraLen = le16(header, 30);
                int commentLen = le16(header, 32);
                pos += 46L + nameLen + extraLen + commentLen;
                if (pos > length) {
                    return Result.NOT_ZIP;
                }
            }
            return Result.OK;
        } catch (Exception ignored) {
            return Result.NOT_ZIP;
        } finally {
            if (raf != null) {
                try {
                    raf.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    public static String message(Result result) {
        switch (result) {
            case ENCRYPTED:
                return "该资源包已加密（需要密码），暂不支持导入。\n请选择未加密的 ZIP 资源包。";
            case EMPTY:
                return AppText.Files.EMPTY_RESOURCE;
            case NOT_ZIP:
                return "文件格式不正确，只能导入 ZIP 格式的资源包。\n请选择有效的 .zip 文件。";
            case OK:
            default:
                return "";
        }
    }

    private static int le16(byte[] data, int offset) {
        return (data[offset] & 0xFF) | ((data[offset + 1] & 0xFF) << 8);
    }

    private static int le32(byte[] data, int offset) {
        return (data[offset] & 0xFF)
                | ((data[offset + 1] & 0xFF) << 8)
                | ((data[offset + 2] & 0xFF) << 16)
                | ((data[offset + 3] & 0xFF) << 24);
    }

    private static long le32u(byte[] data, int offset) {
        return le32(data, offset) & 0xFFFFFFFFL;
    }
}
