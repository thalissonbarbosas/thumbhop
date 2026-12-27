# Android as a console

One screen for emulators and PC games, all from the gamepad: [ES-DE](https://es-de.org) lists the games, [DroidDeck](https://github.com/Droid-Deck/DroidDeck) runs the PC ones, and ThumbHop does the rest of Android.

These steps make games you installed in DroidDeck show up in ES-DE as Steam, Epic Games Store and Ubisoft Connect. A game opens straight from the list, and quitting it brings ES-DE back.

## Before you start

- ES-DE set up, with its `ROMs` and `ES-DE` folders created.
- DroidDeck from [its releases page](https://github.com/Droid-Deck/DroidDeck/releases), signed in to Steam, with at least one game installed. Take the APK with no suffix: the `-pubg`, `-antutu` and `-ludashi` ones use other apps' package names.

## Set it up

1. Create the folder `ROMs/droiddeck`. DroidDeck syncs to one folder only, so the three stores share it and ES-DE tells them apart by file extension.
2. In DroidDeck, open the library, tap **Frontend files** (the two circling arrows) and choose to sync all game files to `ROMs/droiddeck`. It asks for access to all files; see [Without that access](#without-that-access) if you would rather not give it.
3. Copy [es_systems.xml](es_systems.xml) and [es_find_rules.xml](es_find_rules.xml) to `ES-DE/custom_systems`. If you already have files with those names, add the `<system>` and `<emulator>` blocks to yours instead.
4. Close ES-DE completely and open it again. A store appears once it has an installed game.
5. In ThumbHop, open **Apps** and set ES-DE and DroidDeck as the two apps. Home + R1 opens App 1 and Home + L1 opens App 2.

## Add a game later

Install it in DroidDeck, keep DroidDeck open for about 30 seconds so it writes the new file, then restart ES-DE.

## Steam opens but the game does not

This can happen when a Steam session was already open in the background. Go Back in Android to open DroidDeck's menu, tap the red power button, confirm, and open the game from ES-DE again. Ending the session after you download games avoids it.

## Without that access

Skip step 2 and create the files yourself. For a Steam game, make a text file named after it, such as `INSIDE.steam`, holding only its app ID, the number in its Steam store address (`304430`). Nothing updates by itself then.

## What was tested

A Galaxy S24 Ultra with Android 17, a GameSir G8+, ES-DE 3.5.0 and DroidDeck 0.9.0, with one Steam game: about 30 seconds to open and 20 to come back. The Epic and Ubisoft systems load in ES-DE, but no game from those stores was opened. Some themes have no Ubisoft logo and show its name instead.
