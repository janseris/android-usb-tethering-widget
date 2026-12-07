// ToggleActivity.java - what a tap on the widget does, without a visible window: with Shizuku it
// switches USB tethering on or off; without it, it opens Android's tethering screen.
// GPL v2 or later.
package io.github.janseris.usbtether;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import rikka.shizuku.Shizuku;

public final class ToggleActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Shizuku.OnRequestPermissionResultListener permListener = (code, result) -> {
        if (result == PackageManager.PERMISSION_GRANTED) toggle();
        else { Toast.makeText(this, "Shizuku: not allowed - opening the tethering settings", Toast.LENGTH_SHORT).show(); fallback(); }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Tether.shizukuReady()) { toggle(); return; }
        if (Tether.shizukuRunning()) {
            try {
                Shizuku.addRequestPermissionResultListener(permListener);
                Shizuku.requestPermission(1);
                return;
            } catch (Throwable ignored) { }
        }
        fallback();
    }

    private void fallback() {
        if (!Tether.openSettings(this))
            Toast.makeText(this, "No tethering settings screen found", Toast.LENGTH_LONG).show();
        finish();
    }

    private void toggle() {
        boolean turnOn = !Tether.isOn(this);
        TetherWidget.updateAll(this, turnOn ? "Switching on..." : "Switching off...");
        new Thread(() -> {
            String err = Tether.set(turnOn);
            // wait until the interface is up / gone (at most 10 s)
            long until = System.currentTimeMillis() + 10000;
            while (err == null && Tether.isOn(this) != turnOn && System.currentTimeMillis() < until) {
                try { Thread.sleep(500); } catch (InterruptedException ignored) { }
            }
            boolean now = Tether.isOn(this);
            handler.post(() -> {
                TetherWidget.updateAll(this, null);
                String msg;
                if (err != null) msg = "USB tethering: " + err;
                else if (now == turnOn) msg = now ? "USB tethering on" : "USB tethering off";
                else if (turnOn && !Tether.cableConnected(this)) msg = "USB tethering starts when the USB cable is connected";
                else msg = "USB tethering didn't switch - opening the settings";
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                if (err != null || (now != turnOn && !(turnOn && !Tether.cableConnected(this)))) Tether.openSettings(this);
                finish();
            });
        }).start();
    }

    @Override
    protected void onDestroy() {
        try { Shizuku.removeRequestPermissionResultListener(permListener); } catch (Throwable ignored) { }
        super.onDestroy();
    }
}
