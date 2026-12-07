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
import java.util.ArrayList;
import java.util.Collections;

import rikka.shizuku.Shizuku;

final class Tether {
    private Tether() {}

    /** USB tethering is on (see {@link #usbTetherInterface}). */
    static boolean isOn(Context c) {
        return usbTetherInterface(c) != null;
    }

    private static boolean usbName(String n) {
        return n.startsWith("rndis") || n.startsWith("ncm") || n.startsWith("usb");
    }

    /**
     * The tethered USB interface, or null. First from Android's own record: the sticky broadcast
     * "android.net.conn.TETHER_STATE_CHANGED" lists the tethered interfaces ("tetherArray").
     * Else (no broadcast yet): a USB network interface (rndis / ncm / usb) that is up with an
     * IPv4 address.
     */
    static String usbTetherInterface(Context c) {
        try {
            Intent i = c.registerReceiver(null, new IntentFilter("android.net.conn.TETHER_STATE_CHANGED"));
            if (i != null) {
                ArrayList<String> active = i.getStringArrayListExtra("tetherArray");
                if (active != null) {
                    for (String n : active) if (usbName(n)) return n;
                    return null;                    // the record exists: nothing tethered over USB
                }
            }
        } catch (Exception ignored) { }
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!usbName(ni.getName()) || !ni.isUp()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses()))
                    if (a instanceof Inet4Address) return ni.getName();
            }
        } catch (Exception ignored) { }
        return null;
    }

    /** What Android reports as tethered (all kinds), for the window: "rndis0, wlan1" or "none". */
    static String tetheredSummary(Context c) {
        try {
            Intent i = c.registerReceiver(null, new IntentFilter("android.net.conn.TETHER_STATE_CHANGED"));
            if (i == null) return "no tethering record yet";
            ArrayList<String> active = i.getStringArrayListExtra("tetherArray");
            return active == null || active.isEmpty() ? "none" : String.join(", ", active);
        } catch (Exception e) { return "unknown"; }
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
