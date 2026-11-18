package ru.playsoftware.j2meloader.crashes;

import android.app.Application;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 捕获未处理异常，写出完整堆栈并打开独立进程的 ErrorActivity。
 * 主进程随后退出，但错误页仍然可以显示和复制。
 */
public final class SimpleCrashHandler implements Thread.UncaughtExceptionHandler {
    private static final String ERROR_FILE = "last_crash.txt";
    private final Application app;
    private final Thread.UncaughtExceptionHandler delegate;

    private SimpleCrashHandler(Application app, Thread.UncaughtExceptionHandler delegate) {
        this.app = app;
        this.delegate = delegate;
    }

    public static void install(Application app) {
        if (app == null || isErrorProcess(app)) {
            return;
        }
        Thread.UncaughtExceptionHandler current =
                Thread.getDefaultUncaughtExceptionHandler();
        if (current instanceof SimpleCrashHandler) {
            return;
        }
        Thread.setDefaultUncaughtExceptionHandler(new SimpleCrashHandler(app, current));
    }

    private static boolean isErrorProcess(Application app) {
        try {
            String process = app.getApplicationInfo().processName;
            return process != null && process.endsWith(":error");
        } catch (Exception ignored) {
            return false;
        }
    }

    @Override
    public void uncaughtException(Thread thread, Throwable error) {
        File file = null;
        boolean shown = false;
        try {
            String text = describe(thread, error);
            file = new File(app.getFilesDir(), ERROR_FILE);
            FileOutputStream out = new FileOutputStream(file);
            out.write(text.getBytes("UTF-8"));
            out.close();

            Intent intent = new Intent();
            intent.setClassName(app.getPackageName(), "com.mrpbox.emulator.ErrorActivity");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            intent.putExtra("crash_file", file.getAbsolutePath());
            app.startActivity(intent);
            shown = true;
            Thread.sleep(600);
        } catch (Throwable ignored) {
            // Never let the reporter replace the original crash.
        }
        if (shown) {
            // Do not delegate to the system crash dialog: it would cover our
            // own error page.  The :error process keeps the page alive.
            android.os.Process.killProcess(android.os.Process.myPid());
            System.exit(10);
            return;
        }
        if (delegate != null) {
            delegate.uncaughtException(thread, error);
        } else {
            android.os.Process.killProcess(android.os.Process.myPid());
            System.exit(10);
        }
    }

    private String describe(Thread thread, Throwable error) {
        StringBuilder sb = new StringBuilder();
        sb.append("时间：")
                .append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                        .format(new Date()))
                .append('\n');
        sb.append("应用：双界模拟器 ");
        try {
            PackageInfo info = app.getPackageManager()
                    .getPackageInfo(app.getPackageName(), 0);
            sb.append(info.versionName).append(" (").append(info.versionCode).append(")\n");
        } catch (Exception ignored) {
            sb.append("1.0.1 (2)\n");
        }
        sb.append("设备：").append(Build.MANUFACTURER).append(' ')
                .append(Build.MODEL).append('\n');
        sb.append("系统：Android ").append(Build.VERSION.RELEASE)
                .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("进程：").append(app.getApplicationInfo().processName).append('\n');
        sb.append("线程：").append(thread == null ? "未知" : thread.getName()).append("\n\n");
        sb.append(error == null ? "未知错误" : Log.getStackTraceString(error));
        return sb.toString();
    }
}
