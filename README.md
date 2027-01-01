# Stacco

Android app that blocks YouTube Shorts and Instagram Reels, and leaves the rest of both apps alone.

[**Download the latest APK**](https://github.com/JosephPshine63/stacco/releases/latest/download/stacco.apk) · [All releases](https://github.com/JosephPshine63/stacco/releases)

The app is available in English and Italian. It follows the language of your phone.

## What it does

YouTube and Instagram have separate settings and separate daily counts.

- **Block** Shorts or Reels: they close as soon as they open.
- **Limit** them: watch N per day, then they are blocked until midnight.
- **Allow** them, with no limit.
- **Videos from friends**: a Short opened from a link, or a Reel opened from an Instagram chat, stays visible, followed by 2 more (adjustable from 0 to 10). It does not use up the daily limit.
- **Block the section**: always closes the Shorts or Reels tab, whatever the choice above.
- **Pause to reflect**: before a video you are allowed to watch, a page asks why you opened it. It lasts 5 seconds (adjustable from 3 to 15, or off). If you leave, the video does not count towards the limit.
- **Focus**: choose any installed apps and keep them closed for 15 minutes to 4 hours. Ending early takes a 10-second wait. Phone, Settings and the launcher are never in the list.

## Install

| Device | Supported |
|---|---|
| Android 8.0 or later | Yes: [from the phone](#android-from-the-phone), or from a computer with [Windows](#windows), [macOS](#macos) or [Linux](#linux) |
| iPhone and iPad | [No](#iphone-and-ipad) |

### Android: from the phone

1. Download [`stacco.apk`](https://github.com/JosephPshine63/stacco/releases/latest/download/stacco.apk) and open it. If Android asks, allow your browser to install apps.
2. [Turn on the protection](#turn-on-the-protection).

Google Play Protect may stop the installation. It [automatically blocks](https://developers.google.com/android/play-protect/warning-dev-guidance) many apps downloaded from the internet that use an accessibility service, because scams often abuse it. Stacco needs that service to recognise Shorts and Reels. If this happens, [install it from a computer](#android-from-a-computer-with-a-usb-cable). Please keep Play Protect on: it also protects you from apps that really are harmful.

### Android: from a computer, with a USB cable

First [prepare the phone](#prepare-the-phone), then follow the steps for your computer: [Windows](#windows), [macOS](#macos) or [Linux](#linux).

#### Prepare the phone

Menu names vary slightly between brands.

1. Open Settings → About phone and tap **Build number** 7 times, until Android says you are a developer. On Xiaomi phones, tap **MIUI version** or **OS version** instead.
2. Find **Developer options** in Settings (often under System) and turn on **USB debugging**. On Xiaomi phones, also turn on **Install via USB**.

#### Windows

1. Download [Platform-Tools for Windows](https://dl.google.com/android/repository/platform-tools-latest-windows.zip) from Google. Right-click the file and choose **Extract All**.
2. Download [`stacco.apk`](https://github.com/JosephPshine63/stacco/releases/latest/download/stacco.apk) and move it into the extracted `platform-tools` folder, next to `adb.exe`.
3. In that folder, click the File Explorer address bar, type `powershell` and press Enter.
4. Connect the phone with a USB data cable and run:

   ```powershell
   .\adb devices
   ```

   Accept the **Allow USB debugging** request on the phone. The phone must be listed as `device`. If it is missing, install the [USB driver](https://developer.android.com/studio/run/oem-usb) for your phone brand.
5. Install the app. It must answer `Success`:

   ```powershell
   .\adb install -r stacco.apk
   ```

6. [Finish on the phone](#finish-on-the-phone).

#### macOS

1. Download [Platform-Tools for Mac](https://dl.google.com/android/repository/platform-tools-latest-darwin.zip) from Google. Double-click the file to extract it, if your browser has not already done so.
2. Download [`stacco.apk`](https://github.com/JosephPshine63/stacco/releases/latest/download/stacco.apk) and move it into the extracted `platform-tools` folder, next to `adb`.
3. Open **Terminal**, type `cd` followed by a space, drag the `platform-tools` folder onto the window and press Enter.
4. Connect the phone with a USB data cable and run:

   ```bash
   ./adb devices
   ```

   Accept the **Allow USB debugging** request on the phone. The phone must be listed as `device`.
5. Install the app. It must answer `Success`:

   ```bash
   ./adb install -r stacco.apk
   ```

6. [Finish on the phone](#finish-on-the-phone).

#### Linux

1. Install `adb` with the command for your distribution:

   ```bash
   sudo dnf install android-tools   # Fedora
   sudo apt install adb             # Debian, Ubuntu, Mint
   sudo pacman -S android-tools     # Arch, Manjaro
   ```

2. Download [`stacco.apk`](https://github.com/JosephPshine63/stacco/releases/latest/download/stacco.apk) and open a terminal in the folder where you saved it.
3. Connect the phone with a USB data cable and run:

   ```bash
   adb devices
   ```

   Accept the **Allow USB debugging** request on the phone. The phone must be listed as `device`.
4. Install the app. It must answer `Success`:

   ```bash
   adb install -r stacco.apk
   ```

5. [Finish on the phone](#finish-on-the-phone).

#### Finish on the phone

[Turn on the protection](#turn-on-the-protection), then turn **USB debugging** off again: Stacco does not need it.

#### If something goes wrong

| Problem | What to do |
|---|---|
| The phone is not listed | Try another cable or USB port: some cables only charge |
| `unauthorized` | Unlock the phone and accept the request |
| `INSTALL_FAILED_USER_RESTRICTED` | On Xiaomi phones, turn on **Install via USB** in Developer options |

The USB installation has been tested from Linux, on a Motorola with Android 15 where the installation from the phone was blocked.

### Turn on the protection

1. Open Stacco, tap **Turn on protection** and turn on **Stacco Blocker** in the accessibility settings.
2. If Android says the setting is restricted (Android 13 and later), go to Settings → Apps → Stacco → ⋮ → **Allow restricted settings**, then repeat step 1. [Google's explanation](https://support.google.com/android/answer/12623953).

### iPhone and iPad

Stacco cannot be installed on iPhone or iPad, not even from a computer with a cable. It is an Android app, and iOS does not let an app recognise what is on screen in another app and go back for you, which is how Stacco works.

The closest built-in option is Settings → Screen Time → App Limits. It limits the whole YouTube or Instagram app, not only Shorts or Reels.

### Updates

To update, install the new APK over the old one: your settings are kept. Each release also includes a SHA-256 checksum.

## How it works

Stacco is an accessibility service limited to the YouTube and Instagram apps, plus the ones you choose while Focus is active. It recognises the Shorts and Reels players from the identifiers of the on-screen elements and presses Back for you. It does not modify either app.

These identifiers can change when the apps are updated. They are all in [`BlockerConfig.kt`](app/src/main/java/dev/detoxz/app/BlockerConfig.kt). Last checked with YouTube 21.51.370 and Instagram 461 on Android 15, in Italian.

### Privacy

Android warns that an accessibility service can read the screen. Stacco only looks at element identifiers, at which tab is selected and, during Focus, at which of your chosen apps is open. It has no internet permission, and your choices and the daily count stay on the phone.

### Verify the APK

Starting with the release after 0.1.0:

- **VirusTotal**: the release notes link to a public scan by many antivirus engines. An occasional false positive is possible.
- **Build provenance**: GitHub attests that the APK was built from this repository. Check it with the [GitHub CLI](https://cli.github.com):

```bash
gh attestation verify stacco.apk -R JosephPshine63/stacco
```

### Known limits

- On YouTube, Stacco recognises that a Short was opened from a link, not who sent it.
- On Instagram, only Reels opened from a chat count as sent by a friend.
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

Stacco is an independent project, not affiliated with or endorsed by Google, YouTube, Meta or Instagram. Their names are trademarks of their respective owners.

It works only on your own phone. It does not download content, remove ads or use private APIs. The terms of service of these platforms may still restrict tools that interfere with their apps: read the [YouTube terms](https://www.youtube.com/terms) and the [Instagram terms](https://help.instagram.com/581066165581870) and decide for yourself. The software is provided without warranty.

## License

[MIT](LICENSE)
