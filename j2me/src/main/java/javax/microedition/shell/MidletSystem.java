package javax.microedition.shell;

import android.text.TextUtils;
import androidx.annotation.Keep;

import java.util.HashMap;
import java.util.Map;

import javax.microedition.lcdui.Display;

/** {@link java.lang.System} Delegate for Midlet */
@Keep
public final class MidletSystem {
    private static final Map<String, String> PROPERTY = new HashMap<>();

    static void setProperty(String key, String value) {
        PROPERTY.put(key, value);
    }

    public static String getProperty(String key) {
        String value = PROPERTY.get(key);
        if (Display.isMultiTouchSupported() && key.equals("com.nokia.pointer.number")) {
            return Display.getDisplay(null).getPointerNumber();
        }
        // Do not expose the host JVM's "os.name" to MIDlets.  It reports
        // "Linux" on Android, while some feature-phone games assume a Windows
        // string and call substring(0, 7) without checking the length
        // (天龙八部-杀神无双 crashes with StringIndexOutOfBoundsException).
        // "Android" is seven characters and keeps those games on the generic
        // mobile code path instead of the Windows one.
        if (TextUtils.isEmpty(value) && "os.name".equals(key)) {
            return "Android";
        }
        if (TextUtils.isEmpty(value)) value = System.getProperty(key);

        return value;
    }
}
