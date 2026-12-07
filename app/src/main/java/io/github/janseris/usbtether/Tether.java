// Tether.java - USB tethering: is it on, can it be switched (Shizuku), switch it, open Android's
// tethering screen. GPL v2 or later.
package io.github.janseris.usbtether;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.provider.Settings;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;

import rikka.shizuku.Shizuku;

final class Tether {
    private Tether() {}

    /** USB tethering is on: Android's USB network interface (rndis0 / ncm0 / usb0) is up with an IPv4 address. */
    static boolean isOn() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                String n = ni.getName();
                if (!(n.startsWith("rndis") || n.startsWith("ncm") || n.startsWith("usb"))) continue;
                if (!ni.isUp()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses()))
                    if (a instanceof Inet4Address) return true;
            }
        } catch (Exception ignored) { }
        return false;
    }

    /** A USB cable to a computer is connected (from the sticky USB_STATE broadcast). */
    static boolean cableConnected(Context c) {
        try {
            Intent i = c.registerReceiver(null, new IntentFilter("android.hardware.usb.action.USB_STATE"));
            return i != null && i.getBooleanExtra("connected", false);
        } catch (Exception e) { return false; }
    }

    /** Shizuku is running (started by the user). */
    static boolean shizukuRunning() {
        try { return Shizuku.pingBinder(); } catch (Throwable t) { return false; }
    }

    /** Shizuku is running and lets this app use it. */
    static boolean shizukuReady() {
        try {
            return Shizuku.pingBinder() && !Shizuku.isPreV11()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) { return false; }
    }

    /**
     * Switches USB tethering with the adb shell's rights (through Shizuku): the USB function
     * "rndis" makes Android start USB tethering; none (charging only) ends it.
     * Returns null when done, else what went wrong.
     */
    static String set(boolean on) {
        String[] cmd = on ? new String[]{"svc", "usb", "setFunctions", "rndis"}
                : new String[]{"svc", "usb", "setFunctions"};
        try {
            // Shizuku.newProcess is hidden in the 13.x API; it is still there
            Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
            m.setAccessible(true);
            Process p = (Process) m.invoke(null, cmd, null, null);
            StringBuilder err = new StringBuilder();
            try (InputStream es = p.getErrorStream()) {
                byte[] b = new byte[512];
                int n;
                while ((n = es.read(b)) > 0 && err.length() < 500) err.append(new String(b, 0, n));
            }
            int code = p.waitFor();
            return code == 0 ? null : ("exit " + code + " " + err.toString().trim());
        } catch (Throwable t) {
            Throwable c = t.getCause() != null ? t.getCause() : t;
            return c.getClass().getSimpleName() + ": " + c.getMessage();
        }
    }

    /** Opens Android's tethering screen (the USB tethering switch); false if none was found. */
    static boolean openSettings(Context c) {
        String[][] screens = {
                {"com.android.settings", "com.android.settings.Settings$TetherSettingsActivity"},
                {"com.android.settings", "com.android.settings.TetherSettings"},
        };
        for (String[] s : screens) {
            try {
                c.startActivity(new Intent().setComponent(new ComponentName(s[0], s[1]))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return true;
            } catch (ActivityNotFoundException | SecurityException ignored) { }
        }
        try {
            c.startActivity(new Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (Exception e) { return false; }
    }
}
