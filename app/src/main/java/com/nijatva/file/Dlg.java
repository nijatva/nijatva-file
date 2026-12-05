package com.nijatva.file;

import android.app.AlertDialog;
import android.content.Context;
import android.view.ContextThemeWrapper;
import android.view.Window;

/**
 * Every dialog in the app is built through here, so they always get the dark
 * rounded window background regardless of what the platform theme does.
 */
public final class Dlg {

    private Dlg() {}

    public static AlertDialog.Builder b(Context c) {
        Context themed;
        try {
            themed = new ContextThemeWrapper(c, R.style.AppDialogTheme);
        } catch (Throwable t) {
            themed = c;
        }
        return new Builder(themed);
    }

    /** Builder whose dialog forces our background on the window, so it cannot fall back to grey. */
    private static final class Builder extends AlertDialog.Builder {
        Builder(Context c) { super(c); }

        @Override
        public AlertDialog create() {
            AlertDialog d = super.create();
            try {
                Window w = d.getWindow();
                if (w != null) w.setBackgroundDrawableResource(R.drawable.dialog_bg);
            } catch (Throwable ignored) { }
            return d;
        }
    }
}
