package com.nijatva.file;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Categories screen: images, videos, audio, documents, downloads, APKs, archives. */
public class CategoriesActivity extends Activity {

    private static final String[] LABELS = {"Images", "Videos", "Audio", "Documents", "Downloads", "APKs", "Archives"};
    private static final int[] ICONS = {
            R.drawable.ic_cat_images, R.drawable.ic_cat_videos, R.drawable.ic_cat_audio,
            R.drawable.ic_cat_documents, R.drawable.ic_cat_downloads, R.drawable.ic_cat_apk,
            R.drawable.ic_cat_archive};

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.apply(this);

        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(MainActivity.BG);

        LinearLayout header = Ui.row(this);
        header.setPadding(Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16));
        TextView back = Ui.text(this, "\u2190", 24, MainActivity.TEXT, false);
        back.setPadding(0, 0, Ui.dp(this, 14), 0);
        back.setOnClickListener(v -> finish());
        header.addView(back);
        header.addView(Ui.text(this, "Categories", 22, MainActivity.TEXT, true));
        root.addView(header);

        ScrollView sv = new ScrollView(this);
        LinearLayout body = Ui.col(this);
        body.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 28));
        sv.addView(body);

        for (int i = 0; i < LABELS.length; i += 3) {
            LinearLayout row = Ui.row(this);
            for (int j = i; j < Math.min(i + 3, LABELS.length); j++) {
                final int idx = j;
                row.addView(tile(LABELS[j], ICONS[j], () -> open(idx)));
            }
            if (Math.min(i + 3, LABELS.length) - i < 3) {
                // keep the last row aligned with the grid
                for (int k = Math.min(i + 3, LABELS.length) - i; k < 3; k++) {
                    LinearLayout pad = Ui.col(this);
                    pad.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                    row.addView(pad);
                }
            }
            body.addView(row);
        }

        root.addView(sv);
        setContentView(root);
    }

    private void open(int idx) {
        Intent i = new Intent(this, BrowserActivity.class);
        switch (idx) {
            case 0: i.putExtra("category", Fm.CAT_IMAGE); break;
            case 1: i.putExtra("category", Fm.CAT_VIDEO); break;
            case 2: i.putExtra("category", Fm.CAT_AUDIO); break;
            case 3: i.putExtra("category", Fm.CAT_DOC); break;
            case 4: i.putExtra("path", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).getAbsolutePath()); break;
            case 5: i.putExtra("category", Fm.CAT_APK); break;
            default: i.putExtra("category", Fm.CAT_OTHER); break;
        }
        startActivity(i);
    }

    private LinearLayout tile(String label, int iconRes, final Runnable onClick) {
        LinearLayout card = Ui.col(this);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackground(Ui.round(MainActivity.CARD, 16, this, 0, 0));
        card.setPadding(Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), Ui.dp(this, 8));
        card.setLayoutParams(lp);

        ImageView ic = new ImageView(this);
        ic.setImageResource(iconRes);
        ic.setScaleType(ImageView.ScaleType.FIT_CENTER);
        card.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));

        TextView t = Ui.text(this, label, 13, MainActivity.TEXT, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(this, 10), 0, 0);
        card.addView(t);

        card.setOnClickListener(v -> onClick.run());
        Ui.press(card);
        return card;
    }
}
