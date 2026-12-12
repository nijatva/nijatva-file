package com.nijatva.file;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;

import java.io.File;

/**
 * Publishes a starred file to the Nijatva hub, so the launcher's search can find it.
 *
 * Only starred files are published, never the whole tree: the hub allows 500 items per app,
 * and "the files I marked" is a better answer to a search than a listing of every file on the
 * device. Unstarring removes it again.
 *
 * Every call is wrapped: no hub, an older hub, or a permission refusal leaves the file manager
 * working exactly as before.
 *
 * The constants mirror nijatva-core's :contract module, which owns this protocol.
 */
final class Hub {

    private static final Uri ENDPOINT = Uri.parse("content://com.nijatva.hub/search");
    private static final String SCHEME = "nijatva://files/";

    private Hub() { }

    static void publish(Context c, String path) {
        if (c == null || path == null || path.isEmpty()) return;
        File f = new File(path);
        if (!f.exists()) return;

        Bundle b = new Bundle();
        b.putString("type", "file");
        b.putString("title", clip(f.getName(), 200));
        b.putString("snippet", describe(f));
        b.putString("uri", SCHEME + Uri.encode(path));
        b.putLong("modified", f.lastModified());
        call(c, "publish", b);
    }

    static void remove(Context c, String path) {
        if (c == null || path == null || path.isEmpty()) return;
        Bundle b = new Bundle();
        b.putString("uri", SCHEME + Uri.encode(path));
        call(c, "remove", b);
    }

    private static void call(Context c, String method, Bundle b) {
        try {
            ContentResolver r = c.getContentResolver();
            r.call(ENDPOINT, method, null, b);
        } catch (Exception ignored) {
            // No hub, no permission: the file is unaffected.
        }
    }

    /** "report.pdf · 2.4 MB · Download" — enough for a search row. */
    private static String describe(File f) {
        String size = human(f.length());
        File parent = f.getParentFile();
        String where = parent == null ? "" : parent.getName();
        return where.isEmpty() ? size : size + " · " + where;
    }

    private static String human(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format("%.0f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024) return String.format("%.1f MB", mb);
        return String.format("%.2f GB", mb / 1024.0);
    }

    private static String clip(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max);
    }
}
