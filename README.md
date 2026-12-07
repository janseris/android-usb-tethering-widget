# USB Tethering Widget for Android

A 1x1 home-screen widget that shows whether the phone's **USB tethering** is **ON** (blue) or
**OFF** (grey), and switches it with one tap. Small (45 KB), no ads, no internet access of its own.

**Download:** [`release/USBTether-1.0.2.apk`](release/USBTether-1.0.2.apk)

## How the tap works

Android doesn't let ordinary apps switch USB tethering: it needs a system permission that only
system apps (and the USB debugging shell) have. So:

- **With [Shizuku](https://shizuku.rikka.app/) running** and allowing this app, a tap switches USB
  tethering directly, with the rights of the USB debugging shell: `svc usb setFunctions rndis` turns
  it on (Android then starts USB tethering), `svc usb setFunctions` (none, charging only) turns it
  off. A short message says what happened. Switching on without a cable: tethering starts when the
  cable is connected.
- **Without Shizuku** a tap opens Android's tethering screen, where you flip the switch yourself.

The ON / OFF state comes from Android's own record of what is tethered (the sticky broadcast
`android.net.conn.TETHER_STATE_CHANGED`, its list of tethered interfaces), or, before there is one,
from a USB network interface (`rndis` / `ncm` / `usb`) that is up with an IPv4 address. (1.0 and 1.0.1
looked only at the interfaces, which Android 11+ hides from apps: the widget said OFF while USB
tethering was on.) The app's window shows what Android reports as tethered. The widget redraws after its own taps, while the app's window is open, and every
30 minutes (so a switch made in the settings shows up there late).

## Install

1. `adb install -r USBTether-1.0.2.apk` (or copy the APK to the phone and open it).
2. Long-press the home screen > **Widgets** > **USB Tether**, drag it out.
3. For the one-tap switch, Shizuku:
   - install Shizuku from Google Play and open it;
   - start it with **Wireless debugging** (Android 11+, on the phone alone), or from a PC with the
     adb command Shizuku shows under *Start via computer > View command* (current Shizuku versions
     run `libshizuku.so` from the app's folder; the old `start.sh` path no longer exists);
   - open **USB Tether** and tap **Allow this app in Shizuku**.

   Shizuku stops when the phone restarts: start it again the same way.

The app's window shows the tethering state, whether the cable is connected, and the Shizuku state.

## Build

Needs the Android SDK (platform 36) and JDK 17+:

    echo sdk.dir=C:\\Users\\<you>\\AppData\\Local\\Android\\Sdk > local.properties   (or set ANDROID_HOME)
    gradlew assembleRelease

The APK is `app/build/outputs/apk/release/app-release.apk`. Release signing reads
`keystore.properties` (not in git: `storeFile`, `storePassword`, `keyAlias`, `keyPassword`); without
it the release build is signed with the debug key. Keep the keystore: an update has to be signed with
the same key, otherwise Android asks to uninstall the old version first.

Uses Shizuku's API library (`dev.rikka.shizuku:api` / `provider` 13.1.5, Apache 2.0).

## Status

1.0.2. Installed on a Motorola; reading the state fixed in 1.0.2, switching not yet confirmed.

Made in the [gnubox-s80](https://github.com/janseris/gnubox-s80) project (internet for the Nokia
9300 over Bluetooth), where it started.

## License

GPL v2 or later (`LICENSE`). Because the Shizuku library is Apache 2.0, the built APK as a whole is
distributed under the GPL v3.
