# detoxZ

Android app that blocks YouTube Shorts and leaves the rest of YouTube alone. Instagram Reels are next.

[**Download the latest APK**](https://github.com/JosephPshine63/detoxZ/releases/latest/download/detoxZ.apk) · [All releases](https://github.com/JosephPshine63/detoxZ/releases)

The app interface is currently in Italian only.

## What it does

- **Block** Shorts: they close as soon as they open.
- **Limit** them: watch N per day, then they are blocked until midnight.
- **Allow** them, with no limit.
- **Shorts from friends**: a Short opened from a link stays visible, followed by 2 more (adjustable from 0 to 10). It does not use up the daily limit.
- **Block the Shorts section**: always closes the Shorts tab, whatever the choice above.

## Install

| Device | Supported |
|---|---|
| Android 8.0 or later | Yes: [from the phone](#android-from-the-phone) or [from a computer](#android-from-a-computer-with-a-usb-cable) |
| iPhone and iPad | [No](#iphone-and-ipad) |

### Android: from the phone

1. Download [`detoxZ.apk`](https://github.com/JosephPshine63/detoxZ/releases/latest/download/detoxZ.apk) and open it. If Android asks, allow your browser to install apps.
2. [Turn on the protection](#turn-on-the-protection).

Google Play Protect may stop the installation. It [automatically blocks](https://developers.google.com/android/play-protect/warning-dev-guidance) many apps downloaded from the internet that use an accessibility service, because scams often abuse it. detoxZ needs that service to recognise Shorts. If this happens, install it from a computer. Please keep Play Protect on: it also protects you from apps that really are harmful.

### Android: from a computer, with a USB cable

Works from Windows, macOS and Linux. Tested on a Motorola with Android 15 where the installation from the phone was blocked. Menu names vary slightly between brands.

**1. Prepare the phone**

1. Open Settings → About phone and tap **Build number** 7 times, until Android says you are a developer. On Xiaomi phones, tap **MIUI version** or **OS version** instead.
2. Find **Developer options** in Settings (often under System) and turn on **USB debugging**. On Xiaomi phones, also turn on **Install via USB**.

**2. Prepare the computer**

1. Download [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools) from Google and extract the archive. It contains `adb`.
2. Download [`detoxZ.apk`](https://github.com/JosephPshine63/detoxZ/releases/latest/download/detoxZ.apk) and move it into the extracted `platform-tools` folder.
3. Open a terminal in that folder. On Windows, open the folder in File Explorer, type `powershell` in the address bar and press Enter.

**3. Install**

1. Connect the phone with a USB cable that supports data, not only charging.
2. Run this command, then accept the **Allow USB debugging** request on the phone:

   ```bash
   ./adb devices
   ```

   Your phone must be listed as `device`.
3. Install the app. It must answer `Success`:

   ```bash
   ./adb install -r detoxZ.apk
   ```

4. [Turn on the protection](#turn-on-the-protection), then turn **USB debugging** off again: detoxZ does not need it.

| Problem | What to do |
|---|---|
| The phone is not listed | Try another cable or USB port. On Windows you may need the [USB driver](https://developer.android.com/studio/run/oem-usb) for your phone |
| `unauthorized` | Unlock the phone and accept the request |
| `INSTALL_FAILED_USER_RESTRICTED` | On Xiaomi phones, turn on **Install via USB** in Developer options |

### Turn on the protection

1. Open detoxZ, tap **Attiva la protezione** and turn on **detoxZ Blocco** in the accessibility settings.
2. If Android says the setting is restricted (Android 13 and later), go to Settings → Apps → detoxZ → ⋮ → **Allow restricted settings**, then repeat step 1. [Google's explanation](https://support.google.com/android/answer/12623953).

### iPhone and iPad

detoxZ cannot be installed on iPhone or iPad, not even from a computer with a cable. It is an Android app, and iOS does not let an app recognise what is on screen in another app and go back for you, which is how detoxZ works.

The closest built-in option is Settings → Screen Time → App Limits. It limits the whole YouTube app, not only Shorts.

### Updates

To update, install the new APK over the old one: your settings are kept. Each release also includes a SHA-256 checksum.

## How it works

detoxZ is an accessibility service limited to the YouTube app. It recognises the Shorts player from the identifiers of the on-screen elements and presses Back for you. It does not modify YouTube.

These identifiers can change when YouTube is updated. They are all in [`BlockerConfig.kt`](app/src/main/java/dev/detoxz/app/BlockerConfig.kt). Last checked with YouTube 21.51.370 on Android 15, in Italian.

### Privacy

Android warns that an accessibility service can read the screen. detoxZ only looks at element identifiers and at the name of the selected tab. It has no internet permission, and your choices and the daily count stay on the phone.

### Verify the APK

Starting with the release after 0.1.0:

- **VirusTotal**: the release notes link to a public scan by many antivirus engines. An occasional false positive is possible.
- **Build provenance**: GitHub attests that the APK was built from this repository. Check it with the [GitHub CLI](https://cli.github.com):

```bash
gh attestation verify detoxZ.apk -R JosephPshine63/detoxZ
```

### Known limits

- detoxZ recognises that a Short was opened from a link, not who sent it.
- Ads between Shorts are not counted.
- Shorts playing in YouTube's floating window may not be blocked.

## Build

Kotlin, Jetpack Compose (Material 3), minSdk 26. You need JDK 17 and the Android SDK (platform 36).

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest :app:lintDebug
```

Every push to `main` and every pull request runs tests, lint and a debug build. Pushing a tag such as `v0.1.0` builds the signed APK and publishes it as a release.

## Disclaimer

detoxZ is an independent project, not affiliated with or endorsed by Google, YouTube, Meta or Instagram. Their names are trademarks of their respective owners.

It works only on your own phone. It does not download content, remove ads or use private APIs. The terms of service of these platforms may still restrict tools that interfere with their apps: read the [YouTube terms](https://www.youtube.com/terms) and decide for yourself. The software is provided without warranty.

## License

[MIT](LICENSE)
