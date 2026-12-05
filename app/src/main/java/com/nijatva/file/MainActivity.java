package com.nijatva.file;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.List;

/** "Nijatva File" home: storage card, category tiles, sources, quick access, bottom nav. */
public class MainActivity extends Activity {

    static int BG = 0xFF000000, CARD = 0xFF1E1E1E, TEXT = 0xFFFFFFFF, SUB = 0xFF9E9E9E, BLUE = 0xFF2F80ED;

    private TextView storageLine, photosSub, videosSub, audioSub, docsSub, apksSub, archivesSub;
    private SegmentedBar segBar;
    private TextView usedPct, deepCleanLabel;
    private final TextView[] legendVals = new TextView[6];
    private TextView legend;
    private String lastSig;
    private boolean hadAccess;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        lastSig = Theme.apply(this);
        hadAccess = Fm.hasStorageAccess(this);
        buildUi();
        if (!Fm.hasStorageAccess(this)) {
            Toast.makeText(this, "Grant file access to browse storage", Toast.LENGTH_LONG).show();
            Fm.requestStorageAccess(this, 42);
        }
        if (Build.VERSION.SDK_INT >= 30 && !Fm.hasFullAccess(this)) {
            Toast.makeText(this, "Tap ALLOW ALL FILES so APKs, ZIPs and all folders show", Toast.LENGTH_LONG).show();
        }
        refresh();
        autoCleanTrash();

        // default landing page: Home (0), Browse (1) or the last folder (2)
        int landing = Store.landingPage(this);
        if (landing == 1) {
            openDir(Environment.getExternalStorageDirectory());
            finish();
            return;
        }
        if (landing == 2) {
            String last = Store.lastDir(this);
            File lf = last.isEmpty() ? null : new File(last);
            if (lf != null && lf.isDirectory()) {
                openDir(lf);
                finish();
                return;
            }
        }
    }

    private void autoCleanTrash() {
        new Thread(() -> {
            try {
                int days = Store.trashDays(this);
                if (days > 0) Fm.purgeOldTrash(this, days);   // 0 = never auto-empty
            } catch (Exception ignored) { }
        }).start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        String sig = Theme.apply(this);
        if (lastSig != null && !lastSig.equals(sig)) { lastSig = sig; recreate(); return; }
        lastSig = sig;
        boolean acc = Fm.hasStorageAccess(this);
        if (acc != hadAccess) { hadAccess = acc; recreate(); return; }
        refresh();
    }

    private void buildUi() {
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(BG);

        ScrollView sv = new ScrollView(this);
        LinearLayout body = Ui.col(this);
        body.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 18));
        sv.addView(body);
        sv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(sv);

        if (!Fm.hasFullAccess(this) || !Fm.hasStorageAccess(this)) body.addView(accessBanner());

        body.addView(headerBar());
        body.addView(searchBar());
        body.addView(storageCard());

        body.addView(sectionLabel("ALL FILE CATEGORIES (12)", "Tap any category to filter"));
        body.addView(catGrid());
        body.addView(gap(10));
        body.addView(sectionLabel("STORAGE LOCATIONS & MOUNTS", null));
        body.addView(sourcesCard());
        body.addView(gap(10));
        body.addView(sectionLabel("BOOKMARKS", null));
        body.addView(bookmarksCard());

        root.addView(bottomNav());
        setContentView(root);
    }

    private LinearLayout headerBar() {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 12));

        LinearLayout mark = Ui.col(this);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(Ui.round(0x26E06D43, 12, this, 0, 0));
        ImageView ic = new ImageView(this);
        ic.setImageResource(R.drawable.ic_folder);
        ic.setColorFilter(BLUE);
        mark.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
        row.addView(mark, new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));

        TextView t = Ui.text(this, "Nijatva File", 19, TEXT, true);
        t.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 8), 0);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(t);

        TextView pill = Ui.text(this, "\u25CF Offline \u00B7 Zero-GMS", 9, 0xFF22C55E, true);
        pill.setBackground(Ui.round(0x1A22C55E, 20, this, 1, 0x3322C55E));
        pill.setPadding(Ui.dp(this, 9), Ui.dp(this, 5), Ui.dp(this, 9), Ui.dp(this, 5));
        row.addView(pill);
        return row;
    }

    private LinearLayout searchBar() {
        LinearLayout bar = Ui.row(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(Ui.round(CARD, 12, this, 1, Ui.dividerColor(this)));
        bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 11), Ui.dp(this, 12), Ui.dp(this, 11));
        TextView mag = Ui.text(this, "\u2315", 17, SUB, false);
        mag.setPadding(0, 0, Ui.dp(this, 8), 0);
        bar.addView(mag);
        TextView hint = Ui.text(this, "Instant search \u2014 .docx, .xlsx, .apk\u2026", 13, SUB, false);
        hint.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(hint);
        bar.setOnClickListener(v -> openSearch());
        Ui.press(bar);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 12);
        bar.setLayoutParams(lp);
        return bar;
    }

    private LinearLayout storageCard() {
        LinearLayout card = Ui.col(this);
        card.setBackground(Ui.round(CARD, 16, this, 1, Ui.dividerColor(this)));
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));

        LinearLayout head = Ui.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.text(this, "Internal Storage", 14, TEXT, true));
        TextView chip = Ui.text(this, "UFS 3.1", 8, SUB, true);
        chip.setBackground(Ui.round(0x14FFFFFF, 6, this, 0, 0));
        chip.setPadding(Ui.dp(this, 6), Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 2));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = Ui.dp(this, 8);
        head.addView(chip, clp);
        usedPct = Ui.text(this, "\u2014", 20, BLUE, true);
        usedPct.setGravity(Gravity.END);
        usedPct.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(usedPct);
        card.addView(head);

        storageLine = Ui.text(this, "\u2014", 11, SUB, false);
        storageLine.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 10));
        card.addView(storageLine);

        segBar = new SegmentedBar(this);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 8));
        slp.setMargins(0, 0, 0, Ui.dp(this, 4));
        segBar.setLayoutParams(slp);
        segBar.setTrackColor(Ui.dividerColor(this));
        card.addView(segBar);

        card.addView(legendGrid());
        card.addView(deepCleanRow());

        LinearLayout.LayoutParams clp2 = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp2.bottomMargin = Ui.dp(this, 4);
        card.setLayoutParams(clp2);
        return card;
    }

    private LinearLayout legendGrid() {
        LinearLayout wrap = Ui.col(this);
        wrap.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 10));
        String[] labels = {"Photos", "Videos", "Audio", "Docs", "APKs", "Archives"};
        int[] dots = {0xFFFF5252, 0xFF7C4DFF, 0xFF00BCD4, 0xFF2196F3, 0xFF4CAF50, 0xFFFFC107};
        for (int r = 0; r < 3; r++) {
            LinearLayout row = Ui.row(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));
            for (int c = 0; c < 2; c++) {
                final int i = r * 2 + c;
                LinearLayout cell = Ui.row(this);
                cell.setGravity(Gravity.CENTER_VERTICAL);
                cell.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                android.view.View dot = new android.view.View(this);
                dot.setBackground(Ui.round(dots[i], 4, this, 0, 0));
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Ui.dp(this, 8), Ui.dp(this, 8));
                dlp.rightMargin = Ui.dp(this, 8);
                cell.addView(dot, dlp);
                TextView l = Ui.text(this, labels[i], 11, SUB, false);
                l.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                cell.addView(l);
                TextView v = Ui.text(this, "\u2014", 11, TEXT, true);
                legendVals[i] = v;
                cell.addView(v);
                row.addView(cell);
            }
            wrap.addView(row);
        }
        return wrap;
    }

    private LinearLayout deepCleanRow() {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(Ui.round(0x1FE06D43, 12, this, 1, 0x55E06D43));
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 11), Ui.dp(this, 14), Ui.dp(this, 11));
        ImageView ic = new ImageView(this);
        ic.setImageResource(R.drawable.ic_cat_clean);
        row.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20)));
        TextView t = Ui.text(this, "Deep Clean & Junk Analyzer", 13, BLUE, true);
        t.setPadding(Ui.dp(this, 10), 0, 0, 0);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(t);
        deepCleanLabel = Ui.text(this, "\u2192", 13, BLUE, true);
        row.addView(deepCleanLabel);
        row.setOnClickListener(v -> startActivity(new Intent(this, CleanActivity.class)));
        Ui.press(row);
        return row;
    }

    private LinearLayout sectionLabel(String title, String hint) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 8));
        TextView t = Ui.text(this, title, 11, SUB, true);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(t);
        if (hint != null) row.addView(Ui.text(this, hint, 10, 0xFF6B7280, false));
        return row;
    }

    private LinearLayout catGrid() {
        LinearLayout wrap = Ui.col(this);
        String[] names = {"Photos", "Videos", "Music", "Word Docs", "Excel", "PDF/eBook",
                "Slides/PPT", "Archives", "APKs/Apps", "Code/Text", "Downloads", "Safe Vault"};
        int[] icons = {R.drawable.ic_cat_images, R.drawable.ic_cat_videos, R.drawable.ic_cat_audio,
                R.drawable.ic_cat_documents, R.drawable.ic_cat_documents, R.drawable.ic_cat_documents,
                R.drawable.ic_cat_documents, R.drawable.ic_cat_archive, R.drawable.ic_cat_apk,
                R.drawable.ic_cat_file, R.drawable.ic_cat_downloads, R.drawable.ic_cat_safefolder};
        for (int r = 0; r < 3; r++) {
            LinearLayout row = Ui.row(this);
            for (int c = 0; c < 4; c++) {
                final int i = r * 4 + c;
                final int cat = i == 0 ? Fm.CAT_IMAGE : i == 1 ? Fm.CAT_VIDEO : i == 2 ? Fm.CAT_AUDIO
                        : i == 7 ? Fm.CAT_OTHER : i == 8 ? Fm.CAT_APK : Fm.CAT_DOC;
                TextView sub = Ui.text(this, i == 11 ? "AES-256" : "\u2014", 9, SUB, false);
                if (i == 0) photosSub = sub;
                else if (i == 1) videosSub = sub;
                else if (i == 2) audioSub = sub;
                else if (i == 3) docsSub = sub;
                else if (i == 8) apksSub = sub;
                else if (i == 7) archivesSub = sub;
                Runnable act;
                if (i == 10) act = () -> openDir(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS));
                else if (i == 11) act = () -> Vault.open(MainActivity.this);
                else act = () -> openCategory(cat);
                row.addView(catTile(names[i], icons[i], sub, act));
            }
            wrap.addView(row);
        }
        return wrap;
    }

    private LinearLayout catTile(String label, int iconRes, TextView sub, final Runnable onClick) {
        LinearLayout card = Ui.col(this);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackground(Ui.round(CARD, 14, this, 1, Ui.dividerColor(this)));
        card.setPadding(Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), Ui.dp(this, 6));
        card.setLayoutParams(lp);

        ImageView ic = new ImageView(this);
        ic.setImageResource(iconRes);
        ic.setScaleType(ImageView.ScaleType.FIT_CENTER);
        card.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38)));

        TextView t = Ui.text(this, label, 10, TEXT, true);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(1);
        t.setPadding(0, Ui.dp(this, 8), 0, 0);
        card.addView(t);
        sub.setGravity(Gravity.CENTER);
        card.addView(sub);

        card.setOnClickListener(v -> onClick.run());
        Ui.press(card);
        return card;
    }

    private LinearLayout sourcesCard() {
        LinearLayout card = Ui.col(this);
        card.setBackground(Ui.round(CARD, 14, this, 1, Ui.dividerColor(this)));
        long[] st = Fm.storage();
        card.addView(rowItem(R.drawable.ic_folder, 0, "Internal Storage", "/storage/emulated/0", () -> openDir(Environment.getExternalStorageDirectory())));
        for (final File sd : Fm.externalRoots(this)) {
            card.addView(rowItem(R.drawable.ic_folder, 0, sd.getName(), sd.getAbsolutePath(), () -> openDir(sd)));
        }
        card.addView(rowItem(R.drawable.ic_cat_downloads, 0, "Downloads",
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).getAbsolutePath(),
                () -> openDir(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS))));
        card.addView(rowItem(0, 0, "Add source", null, () -> addSource()));
        return card;
    }

    private LinearLayout bookmarksCard() {
        LinearLayout card = Ui.col(this);
        card.setBackground(Ui.round(CARD, 14, this, 1, Ui.dividerColor(this)));
        int pinned = 0;
        for (String sp : Store.starred(this)) {
            File pf = new File(sp);
            if (pf.exists()) {
                card.addView(rowItem(R.drawable.ic_folder, 0, pf.getName(), pf.getAbsolutePath(), () -> openDir(pf)));
                pinned++;
            }
        }
        if (pinned == 0) {
            card.addView(rowItem(0, 0, "Add folders", "Star a folder to pin it here", () -> toast("Open a folder, long-press \u2192 Star")));
        }
        return card;
    }


    private LinearLayout bottomNav() {
        LinearLayout nav = Ui.row(this);
        nav.setBackgroundColor(CARD);
        try { nav.setElevation(Ui.dp(this, 8)); } catch (Exception ignored) { }
        nav.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 11));
        nav.addView(navItem("\u2302", "Home", true, this::refresh));
        nav.addView(navItem("\uD83D\uDCC1", "Browse", false, () -> openDir(Environment.getExternalStorageDirectory())));
        nav.addView(navItem("\u26A1", "Network & Tools", false, () -> startActivity(new Intent(this, ToolsActivity.class))));
        nav.addView(navItem("\u2699", "Settings", false, () -> openSettings()));
        return nav;
    }

    private LinearLayout navItem(String glyph, String label, boolean active, final Runnable action) {
        LinearLayout c = Ui.col(this);
        c.setGravity(Gravity.CENTER);
        c.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView g = Ui.text(this, glyph, 20, active ? BLUE : SUB, false);
        g.setGravity(Gravity.CENTER);
        TextView t = Ui.text(this, label, 12, active ? BLUE : SUB, active);
        t.setGravity(Gravity.CENTER);
        c.addView(g);
        c.addView(t);
        c.setOnClickListener(v -> action.run());
        return c;
    }

    private TextView iconBtn(String glyph, View.OnClickListener l) {
        TextView t = Ui.text(this, glyph, 22, TEXT, false);
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8));
        t.setOnClickListener(l);
        return t;
    }

    private LinearLayout accessBanner() {
        boolean needAll = Build.VERSION.SDK_INT >= 30 && !Fm.hasFullAccess(this);
        LinearLayout card = Ui.col(this);
        card.setBackground(Ui.round(0xFF3A2A00, 14, this, 0, 0));
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, Ui.dp(this, 14));
        card.setLayoutParams(lp);

        card.addView(Ui.text(this, needAll ? "All files access needed" : "File access needed", 15, TEXT, true));
        TextView s = Ui.text(this, needAll
                ? "To see APKs, ZIPs, documents and every folder, allow \u201CAll files access\u201D for Nijatva File."
                : "Allow access so images, videos and music can be listed and opened.", 12, SUB, false);
        s.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 12));
        card.addView(s);

        TextView btn = Ui.text(this, needAll ? "ALLOW ALL FILES" : "GRANT ACCESS", 14, Color.WHITE, true);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(Ui.round(BLUE, 10, this, 0, 0));
        btn.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        btn.setOnClickListener(v -> {
            if (needAll) Fm.requestAllFiles(this);
            else Fm.requestStorageAccess(this, 42);
        });
        card.addView(btn);

        TextView link = Ui.text(this, "Open app settings", 12, BLUE, false);
        link.setPadding(0, Ui.dp(this, 12), 0, 0);
        link.setOnClickListener(v -> Fm.openAppSettings(this));
        card.addView(link);
        return card;
    }

    private void homeMenu(View anchor) {
        android.widget.PopupMenu pm = new android.widget.PopupMenu(this, anchor);
        pm.getMenu().add("Edit");
        pm.getMenu().add("Smart Clean");
        pm.getMenu().add("Device info");
        pm.getMenu().add("App Manager");
        pm.getMenu().add("Recycle Bin");
        pm.getMenu().add("Settings");
        pm.setOnMenuItemClickListener(mi -> {
            String t = mi.getTitle().toString();
            if (t.equals("Settings")) openSettings();
            else if (t.equals("Smart Clean")) startActivity(new Intent(this, ToolsActivity.class));
            else if (t.equals("Device info")) startActivity(new Intent(this, DeviceInfoActivity.class));
            else if (t.equals("App Manager")) startActivity(new Intent(this, AppManagerActivity.class));
            else if (t.equals("Recycle Bin")) startActivity(new Intent(this, RecycleBinActivity.class));
            else toast("Edit");
            return true;
        });
        pm.show();
    }

    private View gap(int h) { return Ui.spacer(this, h); }

    private LinearLayout sectionHeader(String title, final Runnable action) {
        LinearLayout row = Ui.row(this);
        row.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 10));
        TextView t = Ui.text(this, title, 17, TEXT, true);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView chev = Ui.text(this, "\u02C4", 18, SUB, false);
        row.addView(t);
        row.addView(chev);
        row.setOnClickListener(v -> action.run());
        return row;
    }

    private LinearLayout sectionCard(LinearLayout... rows) {
        LinearLayout card = Ui.col(this);
        card.setBackground(Ui.round(CARD, 16, this, 0, 0));
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 6));
        for (LinearLayout r : rows) card.addView(r);
        return card;
    }

    private LinearLayout rowItem(int iconRes, int color, String label, String sub, final Runnable action) {
        LinearLayout r = Ui.row(this);
        r.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        if (iconRes != 0) {
            ImageView ic = new ImageView(this);
            ic.setImageResource(iconRes);
            ic.setScaleType(ImageView.ScaleType.FIT_CENTER);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38));
            ilp.setMargins(0, 0, Ui.dp(this, 14), 0);
            r.addView(ic, ilp);
        } else {
            TextView plus = Ui.text(this, "+", 20, SUB, false);
            plus.setGravity(Gravity.CENTER);
            plus.setBackground(Ui.round(Ui.chipBg(this), 17, this, 1, Ui.dividerColor(this)));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34));
            plp.setMargins(0, 0, Ui.dp(this, 14), 0);
            r.addView(plus, plp);
        }
        LinearLayout c = Ui.col(this);
        c.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        c.addView(Ui.text(this, label, 15, TEXT, true));
        if (sub != null) c.addView(Ui.text(this, sub, 12, SUB, false));
        r.addView(c);
        r.addView(Ui.text(this, "\u203A", 20, SUB, false));
        r.setOnClickListener(v -> action.run());
        return r;
    }

    interface Sub { void set(TextView t); }

    private LinearLayout tile(String label, int iconRes, int color, final Runnable onClick, final Sub subSetter) {
        LinearLayout card = Ui.col(this);
        card.setBackground(Ui.round(CARD, 16, this, 0, 0));
        card.setPadding(Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16));
        card.setGravity(Gravity.CENTER_HORIZONTAL);

        ImageView ic = new ImageView(this);
        ic.setImageResource(iconRes);
        ic.setScaleType(ImageView.ScaleType.FIT_CENTER);
        card.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 50), Ui.dp(this, 50)));

        TextView t = Ui.text(this, label, 13, TEXT, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 2));
        TextView s = Ui.text(this, "", 11, SUB, false);
        s.setGravity(Gravity.CENTER);
        card.addView(t);
        card.addView(s);
        if (subSetter != null) subSetter.set(s);
        card.setOnClickListener(v -> onClick.run());
        pressScale(card);
        try { card.setElevation(Ui.dp(this, 2)); } catch (Exception ignored) { }
        return card;
    }

    private LinearLayout catRow(LinearLayout... cards) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.TOP);
        for (LinearLayout c : cards) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
            c.setLayoutParams(lp);
            row.addView(c);
        }
        return row;
    }

    private LinearLayout legendRow() {
        LinearLayout wrap = Ui.col(this);
        int[][] colors = {{0xFFFF5252}, {0xFF7C4DFF}, {0xFF00BCD4}, {0xFF2196F3}, {0xFF4CAF50}, {0xFF37474F}};
        String[] labels = {"Images", "Videos", "Audio", "Docs", "Apps", "Free"};
        LinearLayout r1 = Ui.row(this);
        LinearLayout r2 = Ui.row(this);
        for (int i = 0; i < labels.length; i++) {
            LinearLayout item = Ui.row(this);
            View dot = new View(this);
            dot.setBackground(Ui.round(colors[i][0], 4, this, 0, 0));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Ui.dp(this, 8), Ui.dp(this, 8));
            dlp.setMargins(0, 0, Ui.dp(this, 5), 0);
            item.addView(dot, dlp);
            item.addView(Ui.text(this, labels[i], 10, MainActivity.SUB, false));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            item.setLayoutParams(ilp);
            if (i < 3) r1.addView(item); else r2.addView(item);
        }
        wrap.addView(r1);
        wrap.addView(r2);
        return wrap;
    }

    private void pressScale(View v) {
        v.setOnTouchListener((view, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start();
            else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL)
                view.animate().scaleX(1f).scaleY(1f).setDuration(90).start();
            return false;
        });
    }

    private long dirSizeQuiet(File f) {
        long t = 0;
        File[] arr = f.listFiles();
        if (arr == null) return 0;
        for (File c : arr) t += c.isDirectory() ? dirSizeQuiet(c) : c.length();
        return t;
    }

    private long catSize(int cat) {
        long t = 0;
        for (File f : Fm.byCategory(this, cat)) t += f.length();
        return t;
    }

    private HorizontalScrollView chipRow() {
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = Ui.row(this);
        row.setPadding(0, 0, 0, Ui.dp(this, 14));
        row.addView(chip("Images", () -> openCategory(Fm.CAT_IMAGE)));
        row.addView(chip("Videos", () -> openCategory(Fm.CAT_VIDEO)));
        row.addView(chip("Audio", () -> openCategory(Fm.CAT_AUDIO)));
        row.addView(chip("Documents", () -> openCategory(Fm.CAT_DOC)));
        row.addView(chip("APKs", () -> openCategory(Fm.CAT_APK)));
        row.addView(chip("Large files", this::openLarge));
        hs.addView(row);
        return hs;
    }

    private TextView chip(String label, final Runnable action) {
        TextView t = Ui.text(this, label, 13, MainActivity.TEXT, true);
        t.setPadding(Ui.dp(this, 16), Ui.dp(this, 9), Ui.dp(this, 16), Ui.dp(this, 9));
        t.setBackground(Ui.round(MainActivity.CARD, 20, this, 0, 0));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, Ui.dp(this, 8), 0);
        t.setLayoutParams(lp);
        t.setOnClickListener(v -> action.run());
        Ui.press(t);
        return t;
    }

    private void openLarge() {
        Intent i = new Intent(this, BrowserActivity.class);
        i.putExtra("large", true);
        startActivity(i);
    }

    private void refresh() {
        Fm.foldersFirst = Store.foldersFirst(this);
        long[] s = Fm.storage();
        long used = s[0] - s[1];
        int pct = s[0] > 0 ? (int) (used * 100 / s[0]) : 0;
        if (usedPct != null) usedPct.setText(pct + "%");
        if (storageLine != null) {
            storageLine.setText(Fm.fmtSize(used) + " used of " + Fm.fmtSize(s[0]) + "  \u00B7  " + Fm.fmtSize(s[1]) + " Free");
        }

        new Thread(() -> {
            long si = catSize(Fm.CAT_IMAGE), sv = catSize(Fm.CAT_VIDEO), sa = catSize(Fm.CAT_AUDIO),
                 sd = catSize(Fm.CAT_DOC), sp = catSize(Fm.CAT_APK);
            final long zsi = si, zsv = sv, zsa = sa, zsd = sd, zsp = sp;
            long known = si + sv + sa + sd + sp;
            long other = Math.max(0, used - known);
            final long fsi = si, fsv = sv, fsa = sa, fsd = sd, fsp = sp, fother = other;
            runOnUiThread(() -> {
                if (segBar != null) {
                    segBar.setSegments(
                            new int[]{0xFFFF5252, 0xFF7C4DFF, 0xFF00BCD4, 0xFF2196F3, 0xFF4CAF50, 0xFF78909C, Ui.dividerColor(this)},
                            new float[]{fsi, fsv, fsa, fsd, fsp, fother, s[1]});
                }
            });
            final String[] out = new String[6];
            try {
                out[0] = String.valueOf(Fm.byCategory(this, Fm.CAT_IMAGE).size());
                out[1] = String.valueOf(Fm.byCategory(this, Fm.CAT_VIDEO).size());
                out[2] = String.valueOf(Fm.byCategory(this, Fm.CAT_AUDIO).size());
                out[3] = String.valueOf(Fm.byCategory(this, Fm.CAT_DOC).size());
                out[4] = String.valueOf(Fm.byCategory(this, Fm.CAT_APK).size());
            } catch (Exception ignored) {
            }
            out[5] = String.valueOf(countArchives());
            final long zarch = catSize(Fm.CAT_OTHER);
            long junk = 0;
            try {
                junk += dirSizeQuiet(getCacheDir());
                if (getExternalCacheDir() != null) junk += dirSizeQuiet(getExternalCacheDir());
                junk += dirSizeQuiet(new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), ".tmp"));
            } catch (Exception ignored) { }
            final long zjunk = junk;
            runOnUiThread(() -> {
                if (photosSub != null) photosSub.setText(out[0] + " files");
                if (videosSub != null) videosSub.setText(out[1] + " files");
                if (audioSub != null) audioSub.setText(out[2] + " files");
                if (docsSub != null) docsSub.setText(out[3] + " files");
                if (apksSub != null) apksSub.setText(out[4] + " files");
                if (archivesSub != null) archivesSub.setText(out[5] + " files");
                if (legendVals[0] != null) legendVals[0].setText(Fm.fmtSize(this, zsi));
                if (legendVals[1] != null) legendVals[1].setText(Fm.fmtSize(this, zsv));
                if (legendVals[2] != null) legendVals[2].setText(Fm.fmtSize(this, zsa));
                if (legendVals[3] != null) legendVals[3].setText(Fm.fmtSize(this, zsd));
                if (legendVals[4] != null) legendVals[4].setText(Fm.fmtSize(this, zsp));
                if (legendVals[5] != null) legendVals[5].setText(Fm.fmtSize(this, zarch));
                if (deepCleanLabel != null && zjunk > 0) deepCleanLabel.setText(Fm.fmtSize(this, zjunk) + "  \u2192");
            });
        }).start();
    }

    private int countArchives() {
        int n = 0;
        File ext = Environment.getExternalStorageDirectory();
        File[] roots = {new File(ext, "Download"), new File(ext, "Downloads"), new File(ext, "Documents")};
        for (File r : roots) n += countArchives(r, 0);
        return n;
    }

    private int countArchives(File dir, int depth) {
        if (dir == null || !dir.exists() || depth > 3) return 0;
        int n = 0;
        File[] arr = dir.listFiles();
        if (arr == null) return 0;
        for (File f : arr) {
            if (f.isDirectory()) n += countArchives(f, depth + 1);
            else {
                String e = Fm.ext(f.getName());
                if (e.equals("zip") || e.equals("rar") || e.equals("7z") || e.equals("tar") || e.equals("gz")) n++;
            }
        }
        return n;
    }

    private void addSource() {
        final String[] opts = {"Bluetooth", "Downloads", "SD card", "Cloud"};
        Dlg.b(this).setTitle("Add source").setItems(opts, (d, w) -> toast(opts[w] + " added")).show();
    }

    private void openCategory(int cat) {
        Intent i = new Intent(this, BrowserActivity.class);
        i.putExtra("category", cat);
        startActivity(i);
    }

    private void openDir(File dir) {
        Intent i = new Intent(this, BrowserActivity.class);
        i.putExtra("path", dir.getAbsolutePath());
        startActivity(i);
    }

    private void openSearch() {
        Intent i = new Intent(this, BrowserActivity.class);
        i.putExtra("path", Environment.getExternalStorageDirectory().getAbsolutePath());
        i.putExtra("search", true);
        startActivity(i);
    }

    private void openSettings() {
        startActivity(new Intent(this, FilesSettingsActivity.class));
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
