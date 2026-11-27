# Remove diagnostic logging from release builds.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static int wtf(...);
    public static int println(...);
}
-assumenosideeffects class java.io.PrintStream {
    public void print(...);
    public void println(...);
    public void printf(...);
}
-renamesourcefileattribute SourceFile

# Keep JNI entry points.
-keepclasseswithmembernames class * {
    native <methods>;
}

# The native layer calls these Java callbacks by name through JNI.
-keep class com.mrpbox.emulator.** { *; }

# EKA2L1 (Symbian) native library looks these classes up with FindClass() and
# calls them through JNI, and the emulator screen is launched by class name.
-keep class com.github.eka2l1.** { *; }
-keep class org.yaml.snakeyaml.** { *; }
-dontwarn com.github.eka2l1.**
-dontwarn org.yaml.snakeyaml.**
-dontwarn com.google.gson.**
-dontwarn io.reactivex.**
-dontwarn org.reactivestreams.**
-dontwarn com.nikita36078.**
-dontwarn yuku.ambilwarna.**
-dontwarn com.skydoves.expandablelayout.**

# Apache Commons Compress looks up optional compressor implementations at
# runtime.  R8 cannot see all of those references, so keep the library intact.
-keep class org.apache.commons.compress.** { *; }
-dontwarn org.apache.commons.compress.**
-dontwarn org.tukaani.xz.**

-keepattributes *Annotation*


# J2ME games are loaded from a separate DEX and resolve these APIs by their
# original class names, so R8 must not rename or remove them.-keep class javax.microedition.** { *; }
-keep class javax.wireless.** { *; }
-keep class javax.bluetooth.** { *; }
-keep class javax.obex.** { *; }
-keep class org.microemu.** { *; }
-keep class com.nokia.** { *; }
-keep class com.motorola.** { *; }
-keep class com.mot.** { *; }
-keep class com.siemens.** { *; }
-keep class com.mascotcapsule.** { *; }
-keep class com.mexa.** { *; }
-keep class com.jblend.** { *; }
-keep class com.kddi.** { *; }
-keep class com.j_phone.** { *; }
-keep class com.samsung.** { *; }
-keep class com.sonyericsson.** { *; }
-keep class com.sprintpcs.** { *; }
-keep class com.vodafone.** { *; }
-keep class com.sun.** { *; }
-keep class mmpp.** { *; }
-keep class ru.woesss.** { *; }
-keep class ru.playsoftware.j2meloader.** { *; }
-keep class com.android.dx.** { *; }
-dontwarn javax.microedition.**
-dontwarn javax.wireless.**
-dontwarn javax.bluetooth.**
-dontwarn javax.obex.**
-dontwarn org.microemu.**
-dontwarn ru.woesss.**
