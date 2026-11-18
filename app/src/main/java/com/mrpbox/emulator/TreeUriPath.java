package com.mrpbox.emulator;

import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.provider.DocumentsContract;

import java.io.File;

/**
 * Converts a SAF tree URI picked by the user into a real filesystem path.
 *
 * <p>The native emulator needs a normal directory path for chdir(), so only
 * folders on the primary shared storage can be used.  That covers the
 * "internal storage" choice offered by the system folder picker.</p>
 */
public final class TreeUriPath {
    private TreeUriPath() {
    }

    public static File resolve(Context context, Uri tree) {
        if (tree == null) {
            return null;
        }
        String docId;
        try {
            docId = DocumentsContract.getTreeDocumentId(tree);
        } catch (Exception e) {
            return null;
        }
        if (docId == null || docId.length() == 0) {
            return null;
        }
        int colon = docId.indexOf(':');
        String type = colon < 0 ? docId : docId.substring(0, colon);
        String relative = colon < 0 ? "" : docId.substring(colon + 1);
        if (!"primary".equalsIgnoreCase(type)) {
            return null;
        }
        File base = Environment.getExternalStorageDirectory();
        return relative.length() == 0 ? base : new File(base, relative);
    }
}
