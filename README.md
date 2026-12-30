# AirPods Android Widget — your AirPods battery on the home screen

An Android widget that shows the battery of **AirPods Pro 2**: left, right, case, and whether they are connected.
No ads, no account, no internet access.

**[⬇ Download the APK](https://github.com/Vollab0/AirpodsAndroidWidget/releases/latest/download/AirpodsAndroidWidget.apk)**
([latest version](../../releases/latest), Android 8 or later, about 250 KB). Available in **English, French, Spanish, German, Italian and Portuguese**.

<p>
  <img src="docs/screenshots/widget.png" alt="The widget: three green rings for the left earbud, the right earbud and the case, with their battery level" width="560">
</p>

> **Built with an AI coding agent.** I chose the features and the look and test the app on my own phone;
> the code was written by **Claude** (Anthropic).

## Why

An iPhone shows the battery of AirPods by itself. On Android you need a third-party app, and the ones I tried
did not work well. This one does a single thing: a clean widget that stays up to date.

## Features

- **Three rings**: left, right and case, with a bolt while charging and red at 20% or less.
- **Connection status**: a green dot when the AirPods are connected.
- **Honest values**: a ring turns dark green when its last reading is old (15 minutes for the earbuds, 3 hours for the case).
- **Four styles** for the center of the rings: icons, percentage, letters or 3D models.
- **A clear app screen**: live preview, all the settings in one place, and a battery badge that turns orange if Android may freeze the widget.
- **Adjustable background**, from fully transparent to solid.
- **Six languages**: English by default, the others in **Language**, at the bottom of the app.
- **Resizable**: the layout adapts, from a small strip to a large card.

<p>
  <img src="docs/screenshots/states.png" alt="Charging with a bolt on the ring, and disconnected with darker rings" width="640">
</p>
<p>
  <img src="docs/screenshots/styles.png" alt="The four styles: icons, percentage, letters, 3D models" width="640">
</p>
<p>
  <img src="docs/screenshots/sizes.png" alt="Three smaller sizes of the widget" width="480">
</p>

<p>
  <img src="docs/screenshots/app.png" alt="The app: live preview, widget settings, device and language" width="300">
</p>

*These pictures are renderings with sample data.*

## Install

1. On your phone, download [`AirpodsAndroidWidget.apk`](https://github.com/Vollab0/AirpodsAndroidWidget/releases/latest/download/AirpodsAndroidWidget.apk).
2. Open it and allow your browser to install apps when Android asks. Play Protect may show a warning,
   because the app is not on the Play Store.
3. In the app, tap **Allow Bluetooth**, then **Keep running in the background** so that Android does not freeze the widget.
4. Put your AirPods in, wait for the levels, then tap **Add to Home**.

To update, install the new version over the old one: your settings are kept.

If you renamed your AirPods and they are not detected, pick them in **Choose my earbuds**.

**No level for the case?** AirPods only send it when at least one earbud is in the case.
Put one in and leave the lid open near the phone for about ten seconds.

**Privacy**: the app does not request internet access, so nothing leaves the phone. On Android 8 to 11 it asks for location,
because those versions require it to scan for Bluetooth devices; the app never reads your position.

## How it works

AirPods regularly broadcast a short Bluetooth Low Energy message that contains their battery levels.
When they connect to the phone, the app listens for a few seconds, keeps the strongest signal, updates the widget,
then rests for about 2 minutes before listening again. It listens longer just after a connection or a disconnection,
when the case is most likely to send its level.

## How it is built

Plain Java, with **no external library**, only the Android APIs.

| File | Role |
| --- | --- |
| [`Pods.java`](app/src/main/java/app/ecouteurs/batterie/Pods.java) | Decodes the Bluetooth message |
| [`Radio.java`](app/src/main/java/app/ecouteurs/batterie/Radio.java) | Permissions, connection status and scanning |
| [`SystemReceiver.java`](app/src/main/java/app/ecouteurs/batterie/SystemReceiver.java), [`ScanReceiver.java`](app/src/main/java/app/ecouteurs/batterie/ScanReceiver.java) | React to connections and to the messages received in the background |
| [`Face.java`](app/src/main/java/app/ecouteurs/batterie/Face.java) | Draws the widget: colors, rings, layouts |
| [`BatteryWidget.java`](app/src/main/java/app/ecouteurs/batterie/BatteryWidget.java) | The home screen widget |
| [`Words.java`](app/src/main/java/app/ecouteurs/batterie/Words.java) | Every text of the app, in the six languages |
| [`Look.java`](app/src/main/java/app/ecouteurs/batterie/Look.java) | Draws the app screen: cards, icons, slider |
| [`MainActivity.java`](app/src/main/java/app/ecouteurs/batterie/MainActivity.java) | The app: live preview and settings |
| [`Store.java`](app/src/main/java/app/ecouteurs/batterie/Store.java), [`State.java`](app/src/main/java/app/ecouteurs/batterie/State.java) | The last known values and the settings |
| [`tools/`](tools/) | Decoder tests, README pictures and the 3D models |

`./preview.sh` tests the decoder and redraws the pictures above with the widget's own drawing code, without a phone. It needs a JDK 11 or later.

## Build the APK

On Ubuntu or Debian, without Gradle or Android Studio:

```bash
sudo apt install default-jdk zip aapt apksigner zipalign dalvik-exchange libandroid-23-java android-framework-res
keytool -genkeypair -keystore my-key.jks -alias app -keyalg RSA -keysize 3072 -validity 20000
KEYSTORE=$PWD/my-key.jks KEYPASS=your-password ./build.sh
```

The result is `build/AirpodsAndroidWidget.apk`. The key that signs the official APK is not in the repository, so a version you build
yourself cannot be installed over an official one: uninstall it first.

### Signing on GitHub

GitHub Actions tests and builds the APK at each push. To sign it with the official key, create two secrets in
*Settings → Secrets and variables → Actions*: `KEYSTORE_BASE64` (the base64-encoded `.jks` file) and `KEYSTORE_PASSWORD`.
Without them, the APK is signed with a temporary key: it installs, but cannot update an official version.

### Publishing a version

Increase `versionCode` and `versionName` in `app/src/main/AndroidManifest.xml` and push to `main`: that is all.
GitHub Actions runs the tests, builds the signed APK and attaches it to a new [release](../../releases).
A push that keeps the same version is built but not published.

## Known limitations

- The translations were written by an AI and have not been reviewed by native speakers.
- Only the AirPods Pro 2 are recognized (Lightning and USB-C).
- Levels go in steps of 10%: that is all the public Bluetooth message contains.
- If someone very close to you has the same model, the app may read theirs, because it keeps the strongest signal.
- Some phones close background apps aggressively and may delay the updates.
- Android does not let a widget blur the wallpaper behind it.

## Credits

Font: [Rubik](https://fonts.google.com/specimen/Rubik), under the SIL Open Font License ([text](app/src/main/assets/Rubik-licence-OFL.txt)).

AirPods is a trademark of Apple Inc. This project is not affiliated with Apple.

## License

No license: all rights reserved, except for the credited parts above. The code is public for reference.
