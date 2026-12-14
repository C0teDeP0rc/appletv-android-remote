# ATV Remote

An Android remote for Apple TV. It talks to your devices directly over your home network, with no account, ads, or analytics.

> **Unofficial project.** Not affiliated with or endorsed by Apple. See [Disclaimer](#disclaimer).  
> This is a fork of [jameskho512/atv-remote](https://github.com/jameskho512/atv-remote) that keeps only the Apple TV remote: the Sony Bravia support has been removed.

<p align="center">
  <img src="docs/screenshots/apple-tv.png" width="40%" alt="Apple TV remote with the now-playing card">
  <img src="docs/screenshots/apple-tv-siri-layout.png" width="40%" alt="Apple TV remote in the Siri Remote layout">
</p>

## Features

- Touchpad: swipe to move around, tap to select, touch and hold for a long press. Touching the edges presses the arrow buttons.
- An optional layout that shows a virtual Remote.
- Back, Home, Play/Pause, Mute, volume, 10-second skip forward and back, previous and next track.
- App launcher, and typing into the TV's text fields from your phone's keyboard, which opens by itself when the TV selects a text field.
- A now-playing card with artwork and a scrub bar for seeking, and a media notification in the notification drawer.
- Power: tap to wake the Apple TV, hold for half a second to put it to sleep. A circle grows around your thumb while you hold.
- The phone's volume keys control the TV.

## Setting up

1. Put your phone on the same Wi-Fi network as the Apple TV and open the app. Apple TVs on your network appear in the list (or use **Add by IP address**).
2. Tap your Apple TV and enter the PIN it shows on the TV.
3. Mute and the now-playing card may need a second pairing ("See what's playing"). If the app asks, enter the code shown on the TV. Without it, those two features won't work.

## Privacy and security

- Pairing keys are stored unencrypted in the app's private storage on your phone.

## Building

You need JDK 17 and the Android SDK (put `sdk.dir=<path to your SDK>` in a `local.properties` file). The app runs on Android 8.0 or newer.

```bash
./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug, or build.bat
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Ready-made APK

Every push builds and tests the app on GitHub Actions. Each push to `main` also publishes the APK on the **latest** release, so you can download it straight from your phone:

https://github.com/C0teDeP0rc/appletv-android-remote/releases/latest/download/atv-remote.apk

Builds are signed with the debug key in `app/debug.keystore` and get an increasing version number, so a new APK installs over the previous one without losing your settings. That key is public: only install APKs from this repository.

## Disclaimer

- ATV Remote is an unofficial project. It is not affiliated with or endorsed by Apple Inc. Apple, Apple TV, Siri, and tvOS are trademarks of Apple Inc. They are used here only to describe which devices the app works with.
- The app uses network protocols that the open-source community worked out for Apple devices (mainly [pyatv](https://github.com/postlund/pyatv)). None of Apple's code, images, or other material is included. Apple could change its protocols and break the app.
- Use at your own risk. The software is provided "as is", without warranty of any kind.

## Licence

Released under the [GNU General Public License v3.0](LICENSE). Parts follow [pyatv](https://github.com/postlund/pyatv) (MIT); see [NOTICE.md](NOTICE.md) for that and other third-party licences. The GPL does not grant any rights to Apple's trademarks.

<a href="https://www.buymeacoffee.com/j.ho"><img src="https://img.buymeacoffee.com/button-api/?text=Buy%20me%20a%20coffee&slug=j.ho&button_colour=5F7FFF&font_colour=ffffff&font_family=Poppins" alt="Buy me a coffee" height="40"></a>
