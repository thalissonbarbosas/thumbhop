# ThumbHop

Control your whole Android phone with a gamepad. Open your game launchers, switch apps, check notifications, type and move a mouse cursor without touching the screen.

No root. In English, Brazilian Portuguese and Spanish, with dark and light themes.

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

1. Install the APK from the [latest release](../../releases/latest).
2. Open ThumbHop, choose "Turn the service on" and allow it under Accessibility.
3. If Android says the setting is restricted, open the app's info page, tap the menu and choose "Allow restricted settings".

## Use

Tap **Home** or **View (−)** for the quick menu. In a game, hold View.

- [All shortcuts, mouse mode and known limits](docs/guide.md)
- [Turn the phone into a console, with Steam and Epic games next to your emulators](docs/android-console/README.md)

**GameSir G8+:** do not hold Home and Menu (+) together. Three seconds resets the controller to factory settings.

## Privacy

ThumbHop is an accessibility service, so it can read the screen and the controller. It uses that to find text fields, keyboard keys and the app in front, and stores only your settings. It goes online only when you check for updates on GitHub, which sees your IP address as on any visit, and never sends what is on the screen or what you press.

## License

[MIT](LICENSE). Icons from [Lucide](https://lucide.dev), under the [ISC license](THIRD_PARTY_LICENSES).
