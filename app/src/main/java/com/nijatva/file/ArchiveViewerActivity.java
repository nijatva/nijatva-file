package com.nijatva.file;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Browse inside a ZIP without extracting it, and pull single files out. */
public class ArchiveViewerActivity extends Activity {

    private File zip;
    private String innerPath = "";
    private ListView list;
    private TextView crumb;
    private TextView subtitle;
    private final List<String> dirs = new ArrayList<>();
    private final List<ZipEntry> files = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.apply(this);
        String path = getIntent() != null ? getIntent().getStringExtra("path") : null;
        if (path == null) { finish(); return; }
        zip = new File(path);
        if (!zip.exists()) { toast("Archive not found"); finish(); return; }
        buildUi();
        load();
    }

    private void buildUi() {
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(MainActivity.BG);

        LinearLayout header = Ui.row(this);
        header.setPadding(Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 10));
        TextView back = Ui.text(this, "\u2190", 24, MainActivity.TEXT, false);
        back.setPadding(0, 0, Ui.dp(this, 14), 0);
        back.setOnClickListener(v -> onBack());
        header.addView(back);
        LinearLayout titles = Ui.col(this);
        titles.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        titles.addView(Ui.text(this, zip.getName(), 18, MainActivity.TEXT, true));
        subtitle = Ui.text(this, "Opening\u2026", 12, MainActivity.SUB, false);
        titles.addView(subtitle);
        header.addView(titles);
        TextView all = Ui.text(this, "EXTRACT ALL", 12, MainActivity.BLUE, true);
        all.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), 0, Ui.dp(this, 6));
        all.setOnClickListener(v -> extractAll());
        header.addView(all);
        root.addView(header);

        crumb = Ui.text(this, zip.getName(), 12, MainActivity.BLUE, true);
        crumb.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 8));
        crumb.setOnClickListener(v -> upOneLevel());
        root.addView(crumb);

        list = new ListView(this);
        list.setDivider(null);
        list.setBackgroundColor(MainActivity.BG);
        list.setAdapter(new Adapter());
        list.setOnItemClickListener((p, v, pos, id) -> {
            if (pos < dirs.size()) {
                innerPath = innerPath + dirs.get(pos) + "/";
                load();
            } else {
                int fi = pos - dirs.size();
                if (fi >= 0 && fi < files.size()) extractOne(files.get(fi));
            }
        });
        root.addView(list, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    private void onBack() {
        if (!innerPath.isEmpty()) { upOneLevel(); return; }
        finish();
    }

    private void upOneLevel() {
        if (innerPath.isEmpty()) { finish(); return; }
        String p = innerPath.endsWith("/") ? innerPath.substring(0, innerPath.length() - 1) : innerPath;
        int idx = p.lastIndexOf('/');
        innerPath = idx >= 0 ? p.substring(0, idx + 1) : "";
        load();
    }

    private void load() {
        subtitle.setText("Reading\u2026");
        final String prefix = innerPath;
        new Thread(() -> {
            final List<String> d = new ArrayList<>();
            final List<ZipEntry> f = new ArrayList<>();
            String err = null;
            ZipFile zf = null;
            try {
                zf = new ZipFile(zip);
                Set<String> seen = new HashSet<>();
                Enumeration<? extends ZipEntry> en = zf.entries();
                while (en.hasMoreElements()) {
                    ZipEntry e = en.nextElement();
                    String n = e.getName();
                    if (!n.startsWith(prefix) || n.equals(prefix)) continue;
                    String rest = n.substring(prefix.length());
                    if (rest.isEmpty()) continue;
                    int slash = rest.indexOf('/');
                    if (slash >= 0) {
                        String dir = rest.substring(0, slash);
                        if (seen.add(dir)) d.add(dir);
                    } else {
                        f.add(e);
                    }
                }
            } catch (Exception ex) {
                err = "Cannot read this archive";
            } finally {
                try { if (zf != null) zf.close(); } catch (Exception ignored) { }
            }
            Collections.sort(d);
            Collections.sort(f, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
            final String e2 = err;
            runOnUiThread(() -> {
                dirs.clear();
                files.clear();
                dirs.addAll(d);
                files.addAll(f);
                crumb.setText(zip.getName() + (innerPath.isEmpty() ? "" : " / " + innerPath.replace("/", " / ")));
                if (e2 != null) subtitle.setText(e2);
                else subtitle.setText((dirs.size() + files.size()) + " item(s) inside");
                ((BaseAdapter) list.getAdapter()).notifyDataSetChanged();
            });
        }).start();
    }

    private void extractOne(final ZipEntry entry) {
        toast("Extracting\u2026");
        new Thread(() -> {
            String msg;
            try {
                File destDir = zip.getParentFile();
                String base = entry.getName();
                int slash = base.lastIndexOf('/');
                if (slash >= 0) base = base.substring(slash + 1);
                File out = new File(destDir, Fm.uniqueName(destDir, base));
                ZipFile zf = new ZipFile(zip);
                InputStream in = zf.getInputStream(entry);
                FileOutputStream fos = new FileOutputStream(out);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                in.close();
                fos.close();
                zf.close();
                msg = "Extracted " + out.getName();
            } catch (Exception e) {
                msg = "Could not extract";
            }
            final String m = msg;
            runOnUiThread(() -> toast(m));
        }).start();
    }

    private void extractAll() {
        toast("Extracting all\u2026");
        new Thread(() -> {
            String msg;
            try {
                File dest = new File(zip.getParentFile(), Fm.uniqueName(zip.getParentFile(), stripExt(zip.getName())));
                if (!dest.exists()) dest.mkdirs();
                Fm.unzip(zip, dest);
                msg = "Extracted to " + dest.getName();
            } catch (Exception e) {
                msg = "Could not extract";
            }
            final String m = msg;
            runOnUiThread(() -> toast(m));
        }).start();
    }

    private String stripExt(String n) {
        int i = n.lastIndexOf('.');
        return i > 0 ? n.substring(0, i) : n;
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    class Adapter extends BaseAdapter {
        public int getCount() { return dirs.size() + files.size(); }
        public Object getItem(int i) { return null; }
        public long getItemId(int i) { return i; }

        public View getView(int pos, View cv, ViewGroup parent) {
            LinearLayout row = Ui.row(ArchiveViewerActivity.this);
            row.setPadding(Ui.dp(ArchiveViewerActivity.this, 16), Ui.dp(ArchiveViewerActivity.this, 12),
                    Ui.dp(ArchiveViewerActivity.this, 16), Ui.dp(ArchiveViewerActivity.this, 12));
            android.widget.ImageView icon = new android.widget.ImageView(ArchiveViewerActivity.this);
            String name;
            String sub;
            if (pos < dirs.size()) {
                name = dirs.get(pos) + "/";
                sub = "Folder";
                icon.setImageResource(R.drawable.ic_folder);
            } else {
                ZipEntry e = files.get(pos - dirs.size());
                String n = e.getName();
                int slash = n.lastIndexOf('/');
                name = slash >= 0 ? n.substring(slash + 1) : n;
                sub = Fm.fmtSize(e.getSize());
                icon.setImageResource(R.drawable.ic_cat_file);
            }
            row.addView(icon, new LinearLayout.LayoutParams(Ui.dp(ArchiveViewerActivity.this, 34), Ui.dp(ArchiveViewerActivity.this, 34)));
            LinearLayout col = Ui.col(ArchiveViewerActivity.this);
            col.setPadding(Ui.dp(ArchiveViewerActivity.this, 14), 0, 0, 0);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            col.addView(Ui.text(ArchiveViewerActivity.this, name, 15, MainActivity.TEXT, false));
            col.addView(Ui.text(ArchiveViewerActivity.this, sub, 11, MainActivity.SUB, false));
            row.addView(col);
            return row;
        }
    }
}
