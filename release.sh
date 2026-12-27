#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
CERT=63faa198d3c9664cdaa76e246df57e96c552765c4288061da068653053252819
TOOLS=${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}/build-tools/36.0.0
VERSION=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' AndroidManifest.xml)
TAG=v$VERSION
APK=thumbhop-$VERSION.apk
die() { echo "error: $1" >&2; exit 1; }

NOTES=$(awk -v h="## [$VERSION]" 'index($0, h) == 1 { on = 1; next } /^## \[/ { on = 0 } on' CHANGELOG.md)
[ -n "$NOTES" ] || die "CHANGELOG.md has no section for $VERSION"

if [ "${1:-}" = publish ]; then
    [ -z "$(git status --porcelain)" ] || die "commit your changes first"
    git fetch -q origin main --tags
    [ "$(git rev-parse HEAD)" = "$(git rev-parse origin/main)" ] || die "HEAD is not origin/main"
    [ -z "$(git tag -l "$TAG")" ] || die "$TAG already exists, bump the version in AndroidManifest.xml"
fi

KEYSTORE=${KEYSTORE:-$HOME/.android/thumbhop-release.keystore}
KEYSTORE_PASSWORD=${KEYSTORE_PASSWORD:-$(security find-generic-password -a thumbhop -s thumbhop-release-keystore -w)}
export KEYSTORE KEYSTORE_PASSWORD
./build.sh
"$TOOLS/apksigner" verify --print-certs out/ThumbHop.apk | grep -q "certificate SHA-256 digest: $CERT$" || die "the APK is not signed with the release key"
mv out/ThumbHop.apk "out/$APK"
(cd out && shasum -a 256 "$APK" > SHA256SUMS)
echo "out/$APK is signed with the release key"
[ "${1:-}" = publish ] || exit 0

git tag -a "$TAG" -m "ThumbHop $VERSION"
git push origin "$TAG"
gh release create "$TAG" "out/$APK" out/SHA256SUMS --verify-tag --title "ThumbHop $VERSION" --notes "$NOTES

---

### Install / verify

- Needs Android 14 or newer. Download \`$APK\` on the phone, open it, then follow the steps in the app.
- To check the download, put \`SHA256SUMS\` in the same folder and run \`shasum -a 256 -c SHA256SUMS\`.
- Signing certificate SHA-256: \`$CERT\`. \`apksigner verify --print-certs $APK\` must show the same value."
