// MainActivity.java - the app's window: state, Switch now, the tethering settings, and how to set
// up Shizuku and the widget. GPL v2 or later.
package io.github.janseris.usbtether;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import rikka.shizuku.Shizuku;

public final class MainActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView state, shizuku;
    private Button allow;

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private TextView text(float sp, boolean bold) {
        TextView t = new TextView(this);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(6), 0, dp(6));
        return t;
    }

    private Button button(LinearLayout root, String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(l);
        root.addView(b);
        return b;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(16));
        state = text(22, true);
        root.addView(state);
        button(root, "Switch USB tethering", v -> startActivity(new Intent(this, ToggleActivity.class)));
        button(root, "Open the tethering settings", v -> Tether.openSettings(this));

        TextView h = text(16, true);
        h.setText("Switching with one tap: Shizuku");
        root.addView(h);
        shizuku = text(14, false);
        root.addView(shizuku);
        allow = button(root, "Allow this app in Shizuku", v -> {
            try { Shizuku.requestPermission(1); } catch (Throwable ignored) { }
        });
        button(root, "Get Shizuku (Google Play)", v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=moe.shizuku.privileged.api")));
            } catch (Exception e) {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api")));
            }
        });

        TextView help = text(14, false);
        help.setText("Android doesn't let ordinary apps switch USB tethering. Shizuku lends this app the "
                + "rights of the USB debugging shell, which may. Without Shizuku the widget opens Android's "
                + "tethering screen, where you flip the switch yourself.\n\n"
                + "Shizuku: install it, open it, start it with \"Wireless debugging\", or from a PC with the adb "
                + "command Shizuku shows under \"Start via computer\" > \"View command\". After every restart "
                + "of the phone start it again. Then tap \"Allow this app in Shizuku\".\n\n"
                + "The widget: long-press the home screen > Widgets > USB Tether. It shows ON / OFF; a tap "
                + "switches. If you switch tethering in the settings, the widget shows it after its next tap "
                + "or within 30 minutes.");
        root.addView(help);

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        sv.setOnApplyWindowInsetsListener((v, insets) -> {
            int top, bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                top = i.top; bottom = i.bottom;
            } else { top = insets.getSystemWindowInsetTop(); bottom = insets.getSystemWindowInsetBottom(); }
            v.setPadding(0, top, 0, bottom);
            return insets;
        });
        setContentView(sv);
    }

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            refresh();
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onResume() { super.onResume(); handler.post(ticker); }
    @Override protected void onPause() { super.onPause(); handler.removeCallbacks(ticker); }

    private void refresh() {
        boolean on = Tether.isOn(this);
        state.setText("USB tethering: " + (on ? "ON (" + Tether.usbTetherInterface(this) + ")" : "OFF")
                + (Tether.cableConnected(this) ? "" : "\n(no USB cable to a computer)")
                + "\nTethered now: " + Tether.tetheredSummary(this));
        boolean running = Tether.shizukuRunning();
        boolean ready = Tether.shizukuReady();
        shizuku.setText(!running ? "Shizuku is not running: the widget opens the tethering settings."
                : ready ? "Shizuku is running and allows this app: the widget switches directly."
                : "Shizuku is running but hasn't allowed this app yet.");
        allow.setVisibility(running && !ready ? View.VISIBLE : View.GONE);
        TetherWidget.updateAll(this, null);
    }
}
