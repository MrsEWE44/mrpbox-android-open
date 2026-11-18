/*
 * Lightweight bridge used by the MRPBox library to install a JAR through the
 * existing J2ME-Loader converter without showing its launcher UI.
 */

package ru.woesss.j2me.installer;

import android.app.Application;
import android.net.Uri;
import java.io.File;

import io.reactivex.Single;
import ru.playsoftware.j2meloader.appsdb.AppRepository;
import ru.playsoftware.j2meloader.config.Config;

public final class JarImportBridge {
    private JarImportBridge() {
    }

    /**
     * Converts and installs one JAR.  Returns {@code null} on success or a
     * short error message on failure.
     */
    public static String install(File jar, Application app, AppRepository repository) {
        return install(jar, app, repository, null);
    }

    /**
     * Same as {@link #install(File, Application, AppRepository)} but also
     * reports the absolute path of the installed app directory through
     * {@code installedPath[0]} when the array is not {@code null}.
     */
    public static String install(File jar, Application app, AppRepository repository,
                                 String[] installedPath) {
        if (jar == null || !jar.isFile()) {
            return "文件不存在";
        }
        repository.awaitInitialSync(5000);
        AppInstaller installer = new AppInstaller(jar.getAbsolutePath(),
                Uri.fromFile(jar), app, repository);
        try {
            int status = Single.create(installer::loadInfo).blockingGet();
            if (status == AppInstaller.STATUS_UNMATCHED
                    || status == AppInstaller.STATUS_NEED_JAD) {
                return "JAR 清单不完整";
            }
            status = Single.create(installer::install).blockingGet();
            if (status != AppInstaller.STATUS_SUCCESS) {
                return "安装失败";
            }
            if (installedPath != null && installedPath.length > 0) {
                File dir = new File(Config.getAppDir(), installer.getAppDirName());
                installedPath[0] = dir.getAbsolutePath();
            }
            return null;
        } catch (Throwable t) {
            String message = t.getMessage();
            return message == null || message.length() == 0 ? "解析失败" : message;
        } finally {
            try {
                installer.clearCache();
            } catch (Throwable ignored) {
            }
            try {
                installer.deleteTemp();
            } catch (Throwable ignored) {
            }
        }
    }
}
