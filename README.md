# ThumbHop

Control all of Android with a gamepad, no touch needed: open your game launchers, pull down notifications, switch or close apps, move a mouse cursor and type.

No root needed. In English, Brazilian Portuguese and Spanish, with dark and light themes.

<p align="center">
  <img src="docs/quick-menu.png" width="49%" alt="Quick menu with two apps, recent apps, notifications, keyboard and mouse mode">
  <img src="docs/shortcuts.png" width="49%" alt="Shortcuts tab, with the button for each action">
</p>
<p align="center">
  <img src="docs/mouse-mode.png" width="49%" alt="Mouse mode, with a cursor moved by the left stick">
  <img src="docs/settings.png" width="49%" alt="Settings tab in the Light theme, with the theme and the language">
</p>

## Install

Needs Android 14 or newer.

1. Download the APK from the [latest release](../../releases/latest) and install it.
2. Open ThumbHop and choose "Turn the service on".
3. Turn on ThumbHop under Accessibility. If Android says the setting is restricted, open the app's info page, tap the menu and choose "Allow restricted settings".

## Updates

In **Settings**, choose "Check for updates". ThumbHop looks for a newer release on GitHub, shows what changed and opens the Android installer, which only accepts an APK signed with the same key. The first time, Android asks you to allow installs from ThumbHop; then choose "Check for updates" again. ThumbHop closes while it updates, and the service stays on.

Versions before 1.2.0 have no such button: install 1.2.0 by hand once.

## Shortcuts

Tap **Home** or **View (−)** for the quick menu, or hold either one and press another button. In games, hold View for the menu, because a tap goes to the game.

| Home or View + | Action |
|---|---|
| R1 | App 1 (Gamedeck by default) |
| L1 | App 2 (ES-DE by default) |
| A | Recent apps: D-pad to pick, A to open, X to close |
| Y | Notifications |
| B | Quick settings |
| X | Keyboard, when the screen has a text field |
| R3 | Mouse mode |
| L3 | ThumbHop settings |

You can change every button and both apps in the settings.

## Mouse mode

It turns on by itself in notifications and the keyboard, and off again when you return to a game or launcher.

| Control | Action | With the keyboard open |
|---|---|---|
| Left stick | Move the cursor, L2 for precision | Same |
| Right stick | Scroll | Same |
| D-pad | Nudge the cursor | Jump from key to key |
| A or R2 | Tap, hold to drag | Type |
| B | Back | Close the keyboard |
| X | Close the app under the cursor in recent apps | Delete |
| Y | Notifications | Space |
| Menu (+) | Recent apps | Enter |
| L1 / R1 | Swipe sideways | Same |

## Use the phone as a console

[This guide](docs/android-console/README.md) puts Steam, Epic and Ubisoft games next to your emulators in ES-DE, with the files to copy.

## GameSir G8+

- **Do not hold Home and Menu (+) together:** three seconds restores the controller's factory settings.
- The back buttons send no signal of their own, but can copy another button: hold M and the back button until it vibrates, press View (−), then press the back button again.

## Limits

- While you play, the game does not receive Home, and it still sees View being pressed.
- Tested on a Galaxy S24 Ultra with Android 17 and the Samsung keyboard. On other keyboards, D-pad key jumping works only if the keyboard exposes its keys to accessibility services.

## Privacy

ThumbHop is an accessibility service, so Android lets it read the screen and the controller. It uses that to find text fields, keyboard keys and the app in front. It stores only your settings.

It uses the internet only when you choose "Check for updates", and only to reach GitHub, which sees your IP address as on any visit. It never sends what is on the screen or what you press. Up to version 1.1.0 it had no internet permission at all.

## Build

Needs JDK 17 or newer and the Android SDK with platform 36 and build-tools 36.0.0. There are no other dependencies.

```bash
ANDROID_HOME=/path/to/sdk ./build.sh
```

The APK lands in `out/ThumbHop.apk`, signed with your debug key.

To release, bump the version in `AndroidManifest.xml`, add its section to `CHANGELOG.md`, push to `main` and run `./release.sh publish`. Without `publish` it only builds the signed APK.

## License

[MIT](LICENSE). Icons from [Lucide](https://lucide.dev), under the [ISC license](THIRD_PARTY_LICENSES).
