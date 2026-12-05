package com.nijatva.file;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/** Settings, grouped exactly as the prototype: General, Appearance, File management, Privacy, Storage, About. */
public class FilesSettingsActivity extends Activity {

    private interface BoolCb { void set(boolean v); }
    private interface IntCb { void set(int v); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.apply(this);
        build();
    }

    private void build() {
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(MainActivity.BG);

        LinearLayout header = Ui.row(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 10));
        TextView back = Ui.text(this, "\u2190", 24, MainActivity.TEXT, false);
        back.setPadding(0, 0, Ui.dp(this, 14), 0);
        back.setOnClickListener(v -> finish());
        header.addView(back);
        header.addView(Ui.text(this, "Settings", 22, MainActivity.TEXT, true));
        root.addView(header);

        ScrollView sv = new ScrollView(this);
        LinearLayout body = Ui.col(this);
        body.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 26));
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // ---------- 16.1 General ----------
        LinearLayout general = card("General");
        general.addView(selectRow("Default landing page", "Home \u00B7 Browse \u00B7 Last opened tab",
                new String[]{"Home", "Browse", "Last opened tab"}, Store.landingPage(this),
                v -> { Store.setLandingPage(this, v); }));
        general.addView(actionRow("Default folder for Browse",
                Store.defaultFolder(this).isEmpty() ? "/storage/emulated/0" : Store.defaultFolder(this),
                this::pickDefaultFolder));
        general.addView(selectRow("File opening behaviour", "Built-in viewer \u00B7 Always ask \u00B7 System app",
                new String[]{"Built-in viewer", "Always ask", "System app"}, Store.openMode(this),
                v -> Store.setOpenMode(this, v)));
        general.addView(selectRow("Language", "System \u00B7 English \u00B7 \u0939\u093F\u0928\u094D\u0926\u0940",
                new String[]{"System", "English", "\u0939\u093F\u0928\u094D\u0926\u0940"}, 0,
                v -> toast(v == 2 ? "Hindi strings ship with the suite build" : "Language: " + (v == 0 ? "System" : "English"))));
        general.addView(toggleRow("Confirm before exit", "Double-back to leave the app", Store.confirmExit(this),
                v -> Store.setConfirmExit(this, v)));
        body.addView(general);

        // ---------- 16.2 Appearance ----------
        LinearLayout look = card("Appearance");
        look.addView(selectRow("Theme", "AMOLED black \u00B7 Dark \u00B7 Light \u00B7 System",
                new String[]{"AMOLED black", "Dark", "Light", "System"}, themeIndex(),
                v -> { Store.setThemeMode(this, new int[]{3, 1, 2, 0}[v]); recreate(); }));
        look.addView(accentRow());
        look.addView(selectRow("Default view", "List \u00B7 Grid \u00B7 Waterfall \u00B7 Compact",
                new String[]{"List", "Grid", "Waterfall", "Compact"}, Math.min(3, Store.viewMode(this)),
                v -> Store.setViewMode(this, v)));
        look.addView(toggleRow("Animations", "Press feedback and screen transitions", Store.animations(this),
                v -> Store.setAnimations(this, v)));
        look.addView(toggleRow("Show file extensions", "Appends the extension in the name column", Store.showExt(this),
                v -> Store.setShowExt(this, v)));
        body.addView(look);

        // ---------- 16.3 File management ----------
        LinearLayout files = card("File management");
        files.addView(toggleRow("Show hidden files", "Dot-files visible everywhere", Store.showHidden(this),
                v -> Store.setShowHidden(this, v)));
        files.addView(toggleRow("Confirm before delete", "Dialog naming the files", Store.confirmDelete(this),
                v -> Store.setConfirmDelete(this, v)));
        files.addView(selectRow("Delete behaviour", "Move to Trash \u00B7 Delete permanently",
                new String[]{"Move to Trash", "Delete permanently"}, Store.deleteMode(this),
                v -> Store.setDeleteMode(this, v)));
        files.addView(selectRow("Trash auto-empty", "7 \u00B7 30 \u00B7 90 days \u00B7 Never",
                new String[]{"7 days", "30 days", "90 days", "Never"}, trashIndex(),
                v -> Store.setTrashDays(this, new int[]{7, 30, 90, 0}[v])));
        files.addView(selectRow("Conflict resolution", "Ask \u00B7 Keep both \u00B7 Replace \u00B7 Skip",
                new String[]{"Ask", "Keep both", "Replace", "Skip"}, Store.conflictMode(this),
                v -> Store.setConflictMode(this, v)));
        files.addView(toggleRow("Folders first", "Folders always above files", Store.foldersFirst(this),
                v -> Store.setFoldersFirst(this, v)));
        body.addView(files);

        // ---------- 16.4 Privacy & security ----------
        LinearLayout privacy = card("Privacy & security");
        privacy.addView(actionRow("Safe Vault & PIN", "PIN-protected folder", () -> Vault.open(this)));
        privacy.addView(toggleRow("Biometric unlock", "Use the device fingerprint or face", Store.biometric(this),
                v -> Store.setBiometric(this, v)));
        privacy.addView(selectRow("Auto-lock vault", "Immediately \u00B7 30 s \u00B7 1 min \u00B7 5 min",
                new String[]{"Immediately", "30 s", "1 min", "5 min"}, Store.vaultAutoLock(this),
                v -> Store.setVaultAutoLock(this, v)));
        privacy.addView(toggleRow("Hide vault from recents", "FLAG_SECURE on vault screens", Store.hideVaultRecents(this),
                v -> Store.setHideVaultRecents(this, v)));
        privacy.addView(actionRow("Full storage access",
                Fm.hasFullAccess(this) ? "Granted" : "Not granted", () -> {
                    if (android.os.Build.VERSION.SDK_INT >= 30) Fm.requestAllFiles(this);
                    else Fm.requestStorageAccess(this, 42);
                }));
        privacy.addView(actionRow("Privacy information", "Every permission and what it is for",
                () -> Dlg.b(this).setTitle("Privacy").setMessage(
                        "\u2022 No INTERNET permission in this build.\n" +
                        "\u2022 No accounts, no ads, no analytics, no crash reporting.\n" +
                        "\u2022 Nothing leaves the device.\n" +
                        "\u2022 Storage access is used only to read and write your files.\n" +
                        "\u2022 The Safe folder PIN is stored as a salted hash, never in plain text.")
                        .setPositiveButton("OK", null).show()));
        body.addView(privacy);

        // ---------- 16.5 Storage ----------
        LinearLayout storage = card("Storage");
        storage.addView(actionRow("Storage analyser & junk", "Large files, duplicates, empty folders",
                () -> startActivity(new Intent(this, StorageAnalysisActivity.class))));
        storage.addView(actionRow("Cache management", "Clear this app's cache", () -> {
            long n = clearCache();
            toast("Cleared " + Fm.fmtSize(n));
        }));
        storage.addView(actionRow("Trash management", "Restore or empty deleted files",
                () -> startActivity(new Intent(this, RecycleBinActivity.class))));
        storage.addView(selectRow("Large-file threshold", "10 \u00B7 50 \u00B7 100 \u00B7 500 MB",
                new String[]{"10 MB", "50 MB", "100 MB", "500 MB"}, largeIndex(),
                v -> Store.setLargeThreshold(this, new int[]{10, 50, 100, 500}[v])));
        body.addView(storage);

        // ---------- 16.6 About ----------
        LinearLayout about = card("About");
        about.addView(infoRow("App version", Fm.versionName(this)));
        about.addView(infoRow("Developer", "Vasudev Dangaya"));
        about.addView(linkRow("GitHub", "github.com/vasudev-work", "https://github.com/vasudev-work"));
        about.addView(linkRow("Website", "nijatva.github.io", "https://nijatva.github.io/"));
        about.addView(linkRow("Contact", "Vasudev.work@rediffmail.com", "mailto:Vasudev.work@rediffmail.com"));
        about.addView(actionRow("Privacy policy", "Read in the app", () -> Dlg.b(this).setTitle("Privacy policy")
                .setMessage("Nijatva File Manager runs entirely on your device. It collects nothing, sends nothing, " +
                        "and asks for storage access only to manage your files. Deleting a file moves it to a local " +
                        "Trash you can restore; nothing is uploaded anywhere.")
                .setPositiveButton("OK", null).show()));
        about.addView(actionRow("Open-source licences", "Libraries bundled with this app",
                () -> Dlg.b(this).setTitle("Licences").setMessage(
                        "This app bundles no third-party libraries.\n\n" +
                        "Android framework classes are used under the Android SDK licence.\n" +
                        "The Nijatva signature module is MIT licensed.")
                        .setPositiveButton("OK", null).show()));
        body.addView(about);

        setContentView(root);
    }

    // ---------- builders ----------

    private LinearLayout card(String title) {
        LinearLayout c = Ui.col(this);
        c.setBackground(Ui.round(MainActivity.CARD, 16, this, 1, Ui.dividerColor(this)));
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 12);
        c.setLayoutParams(lp);
        TextView t = Ui.text(this, title.toUpperCase(), 11, MainActivity.BLUE, true);
        t.setPadding(0, 0, 0, Ui.dp(this, 6));
        c.addView(t);
        return c;
    }

    private LinearLayout baseRow(String label, String desc) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Ui.dp(this, 48));
        row.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        LinearLayout col = Ui.col(this);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(Ui.text(this, label, 13, MainActivity.TEXT, true));
        if (desc != null && !desc.isEmpty()) {
            TextView d = Ui.text(this, desc, 11, MainActivity.SUB, false);
            d.setPadding(0, Ui.dp(this, 1), 0, 0);
            col.addView(d);
        }
        row.addView(col);
        return row;
    }

    private View toggleRow(String label, String desc, boolean current, final BoolCb cb) {
        LinearLayout row = baseRow(label, desc);
        Switch sw = new Switch(this);
        sw.setChecked(current);
        sw.setOnCheckedChangeListener((btn, v) -> cb.set(v));
        row.addView(sw);
        return row;
    }

    private View selectRow(String label, String desc, final String[] options, int current, final IntCb cb) {
        LinearLayout row = baseRow(label, desc);
        final TextView value = Ui.text(this, options[Math.max(0, Math.min(options.length - 1, current))],
                11, MainActivity.TEXT, true);
        value.setBackground(Ui.round(MainActivity.BG, 10, this, 1, Ui.dividerColor(this)));
        value.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        row.addView(value);
        row.setOnClickListener(v -> Dlg.b(this).setTitle(label)
                .setItems(options, (d, which) -> {
                    cb.set(which);
                    value.setText(options[which]);
                }).show());
        return row;
    }

    private View actionRow(String label, String value, final Runnable action) {
        LinearLayout row = baseRow(label, value);
        row.addView(Ui.text(this, "\u203A", 18, MainActivity.SUB, false));
        row.setOnClickListener(v -> action.run());
        Ui.press(row);
        return row;
    }

    private View infoRow(String label, String value) {
        LinearLayout row = baseRow(label, null);
        row.addView(Ui.text(this, value, 12, MainActivity.SUB, false));
        return row;
    }

    private View linkRow(String label, String value, final String url) {
        LinearLayout row = baseRow(label, value);
        row.setOnClickListener(v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
            catch (Exception e) { toast("No app to open this link"); }
        });
        Ui.press(row);
        return row;
    }

    private View accentRow() {
        LinearLayout row = baseRow("Accent colour", "Terracotta \u00B7 Haldi \u00B7 Indigo \u00B7 Leaf");
        LinearLayout dots = Ui.row(this);
        final int[] colours = {0xFFE85D2A, 0xFFEAB308, 0xFF4F46E5, 0xFF16A34A};
        int active = Store.accentMode(this);
        for (int i = 0; i < colours.length; i++) {
            final int idx = i;
            View dot = new View(this);
            dot.setBackground(Ui.round(colours[i], 12, this,
                    idx == active ? 2 : 0, idx == active ? MainActivity.TEXT : 0));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24));
            lp.leftMargin = Ui.dp(this, 6);
            dot.setOnClickListener(v -> { Store.setAccentMode(this, idx); recreate(); });
            dots.addView(dot, lp);
        }
        row.addView(dots);
        return row;
    }

    // ---------- helpers ----------

    private int themeIndex() {
        int m = Store.themeMode(this);
        return m == 3 ? 0 : m == 1 ? 1 : m == 2 ? 2 : 3;
    }

    private int trashIndex() {
        int d = Store.trashDays(this);
        return d == 7 ? 0 : d == 30 ? 1 : d == 90 ? 2 : 3;
    }

    private int largeIndex() {
        int v = Store.largeThreshold(this);
        return v == 10 ? 0 : v == 50 ? 1 : v == 100 ? 2 : 3;
    }

    private void pickDefaultFolder() {
        final EditText in = new EditText(this);
        in.setText(Store.defaultFolder(this).isEmpty()
                ? Environment.getExternalStorageDirectory().getAbsolutePath()
                : Store.defaultFolder(this));
        Dlg.b(this).setTitle("Default folder for Browse").setView(in)
                .setPositiveButton("Save", (d, w) -> {
                    Store.setDefaultFolder(this, in.getText().toString().trim());
                    recreate();
                })
                .setNegativeButton("Cancel", null).show();
    }

    private long clearCache() {
        long before = sizeOf(getCacheDir());
        deleteTree(getCacheDir());
        if (getExternalCacheDir() != null) deleteTree(getExternalCacheDir());
        return before;
    }

    private long sizeOf(java.io.File f) {
        long t = 0;
        java.io.File[] arr = f.listFiles();
        if (arr == null) return 0;
        for (java.io.File c : arr) t += c.isDirectory() ? sizeOf(c) : c.length();
        return t;
    }

    private void deleteTree(java.io.File f) {
        java.io.File[] arr = f.listFiles();
        if (arr == null) return;
        for (java.io.File c : arr) {
            if (c.isDirectory()) deleteTree(c);
            c.delete();
        }
    }

    private void toast(String s) {
        android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show();
    }
}
