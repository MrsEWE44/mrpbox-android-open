package com.mrpbox.emulator;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Compatibility helpers for MRP packages that contain two start.mr files.
 *
 * <p>Some commercial packages ship two loaders with the same entry name:
 * the first one targets the old mrc_loader, the second one targets
 * cfunction.ext and performs an SDK-key check.  The mrpbox core always picks
 * the first entry, which can leave such games on an incompatible loader.
 * We make a cached copy of the MRP with the two start.mr entries swapped so
 * the cfunction-compatible loader is used, and create the key file expected
 * by that loader.</p>
 */
public final class MrpCompat {
    private static final String SDK_KEY = "sdk_key.dat";

    private MrpCompat() {
    }

    /**
     * Returns a runnable MRP file.  For ordinary packages this is the
     * original file; for packages with two start.mr entries a cached patched
     * copy is returned.
     */
    public static File prepareForRun(Context context, File original) {
        if (context == null || original == null || !original.isFile()) {
            return original;
        }
        /*
         * Do not rewrite the package.  The duplicate-start.mr swap changed
         * the entry point for ordinary MRPs and broke otherwise working
         * games.  The runtime already selects the vendor's first start.mr.
         */
        return original;
    }

    /**
     * Creates the sdk_key.dat expected by the cfunction loader.
     *
     * <p>The key is three MD5 digests over the mythroad custom-Base64 form of
     * device/version strings.  The constants match the runtime in
     * cfunction.ext (MR_VERSION 1968, IMEI 864086040622841, hsman/hstype
     * "mrpbox").</p>
     */
    public static void writeSdkKey(Context context) {
        if (context == null) {
            return;
        }
        try {
            File dir = DataPaths.getMythroad(context);
            if (!dir.exists() && !dir.mkdirs()) {
                return;
            }
            File target = new File(dir, SDK_KEY);
            byte[] key = buildSdkKey();
            if (target.isFile() && target.length() == key.length
                    && sameBytes(target, key)) {
                return;
            }
            File temp = new File(dir, SDK_KEY + ".tmp");
            FileOutputStream out = new FileOutputStream(temp);
            try {
                out.write(key);
            } finally {
                out.close();
            }
            if (!temp.renameTo(target)) {
                target.delete();
                if (!temp.renameTo(target)) {
                    temp.delete();
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static byte[] buildSdkKey() throws Exception {
        String imei = "864086040622841\0";
        String hsman = "mrpbox";
        String hstype = "mrpbox";
        String vmver = "1968";

        byte[] first = (vmver + imei.substring(2)).getBytes(StandardCharsets.ISO_8859_1);
        byte[] second = (imei.substring(1, 7) + hsman + hstype.substring(1))
                .getBytes(StandardCharsets.ISO_8859_1);
        byte[] third = (imei.substring(8, 14) + hstype.substring(0, 3))
                .getBytes(StandardCharsets.ISO_8859_1);

        ByteArrayOutputStream key = new ByteArrayOutputStream(48);
        key.write(md5(mrBase64(first)));
        key.write(md5(mrBase64(second)));
        key.write(md5(mrBase64(third)));
        return key.toByteArray();
    }

    private static byte[] md5(String text) throws Exception {
        return MessageDigest.getInstance("MD5")
                .digest(text.getBytes(StandardCharsets.ISO_8859_1));
    }

    /** Base64 variant used by mythroad's mr_base64.c (alphabet is shuffled). */
    private static String mrBase64(byte[] input) {
        StringBuilder sb = new StringBuilder((input.length + 2) / 3 * 4);
        int i = 0;
        while (i + 3 <= input.length) {
            int b0 = input[i] & 0xFF;
            int b1 = input[i + 1] & 0xFF;
            int b2 = input[i + 2] & 0xFF;
            sb.append(encodeChar(b0 >> 2));
            sb.append(encodeChar(((b0 & 3) << 4) | (b1 >> 4)));
            sb.append(encodeChar(((b1 & 15) << 2) | (b2 >> 6)));
            sb.append(encodeChar(b2 & 63));
            i += 3;
        }
        int remaining = input.length - i;
        if (remaining > 0) {
            int b0 = input[i] & 0xFF;
            int b1 = remaining > 1 ? input[i + 1] & 0xFF : 0;
            int b2 = remaining > 2 ? input[i + 2] & 0xFF : 0;
            sb.append(encodeChar(b0 >> 2));
            sb.append(encodeChar(((b0 & 3) << 4) | (b1 >> 4)));
            sb.append(encodeChar(((b1 & 15) << 2) | (b2 >> 6)));
            sb.append(encodeChar(b2 & 63));
            int padding = 3 - remaining;
            for (int p = 0; p < padding; p++) {
                sb.setCharAt(sb.length() - 1 - p, '=');
            }
        }
        return sb.toString();
    }

    private static char encodeChar(int value) {
        if (value == 7) {
            return 'D';
        }
        if (value == 14) {
            return 'h';
        }
        if (value == 59) {
            return '/';
        }
        if (value >= 11 && value <= 36) {
            return (char) ('A' + value - 11);
        }
        if (value >= 47 && value <= 61) {
            return (char) ('l' + value - 47);
        }
        if (value <= 10) {
            return (char) ('a' + value);
        }
        if (value >= 37 && value <= 46) {
            return (char) ('0' + value - 37);
        }
        if (value == 62) {
            return '+';
        }
        if (value == 63) {
            return 'x';
        }
        return '?';
    }

    private static byte[] readAll(File file) throws Exception {
        FileInputStream in = new FileInputStream(file);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream((int) file.length());
            byte[] buffer = new byte[65536];
            int n;
            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
            return out.toByteArray();
        } finally {
            in.close();
        }
    }

    private static boolean sameBytes(File file, byte[] expected) {
        try {
            if (file.length() != expected.length) {
                return false;
            }
            byte[] actual = readAll(file);
            if (actual.length != expected.length) {
                return false;
            }
            for (int i = 0; i < expected.length; i++) {
                if (actual[i] != expected[i]) {
                    return false;
                }
            }
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }
}
