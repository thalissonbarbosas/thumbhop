# ThumbHop

Android gamepad launcher in plain Java, no Gradle and no dependencies: `build.sh` runs `aapt2`, `javac`, `d8` and `apksigner` from the Android SDK. Needs Android 14 or newer. See `docs/guide.md` for the shortcuts, the limits and the build.

## Tests

- `./build.sh` must pass before every commit: it compiles with `-Xlint:all` and runs the self-checks in `KeyGrid` before it packs the APK.
- Logic that does not need Android lives in a class with no `android.*` import and a `main` check, like `KeyGrid`; a new one gets its own line in `build.sh`. Every new rule or fix adds a check with the expected value written by hand.
- A bug fix starts with a check that fails.
- Anything that needs the device (the service, the menu, the cursor) is proved on a phone with a gamepad; say what was tried in the PR body.
- A new string needs its English, Portuguese and Spanish text in `res/values*/strings.xml`.

## Practices

- Smallest diff that keeps the design clean; follow the layout of `src/dev/thalisson/thumbhop/`.
- New colors go in `Theme` (the status dot in `MainActivity` and the cursor in `CursorView` still have their own); icon colors live in `res/drawable/logo_*.xml` and `res/values/colors.xml`, and the monochrome icon stays a single color.
- No code comments: a name or a smaller method carries the meaning, the reason goes in the PR body.
- No network and no permissions beyond the accessibility service, which the person agrees to in `openAccessibility` before Android's settings open. Google Play requires both.
- No dependency for a few lines of code.

## Git, CI and releases

- Base `main`; branches `feature/<slug>`, `bugfix/<slug>`, `fix/<slug>` or `chore/<slug>`, kebab-case, never `claude`.
- Conventional commits, one concern each, no `Co-Authored-By`, never `--no-verify`.
- One PR per concern, squash merge only on Thalisson's go.
- CI runs only by hand: `gh workflow run ci.yml --ref <branch>`. Never add a push or PR trigger.
- A release is a PR that bumps `versionCode` and `versionName` in `AndroidManifest.xml` and adds the `CHANGELOG.md` section, then `./release.sh publish` from `main` signs with the release key from the Keychain and publishes `vX.Y.Z`; `./play.sh` makes the Play bundle with the same key.
