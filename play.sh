#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}
TOOLS=$SDK/build-tools/36.0.0
JAR=$SDK/platforms/android-36/android.jar
BUNDLETOOL_VERSION=1.18.3
BUNDLETOOL_SHA=a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29
VERSION=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' AndroidManifest.xml)
AAB=out/thumbhop-$VERSION.aab

./build.sh
BUNDLETOOL=out/bundletool.jar
curl -fsSL -o "$BUNDLETOOL" "https://github.com/google/bundletool/releases/download/$BUNDLETOOL_VERSION/bundletool-all-$BUNDLETOOL_VERSION.jar"
echo "$BUNDLETOOL_SHA  $BUNDLETOOL" | shasum -a 256 -c - >/dev/null

"$TOOLS/aapt2" link --proto-format -o out/proto.apk -I "$JAR" --manifest AndroidManifest.xml out/res.zip
mkdir -p out/module/manifest out/module/dex
unzip -qo out/proto.apk -d out/module
mv out/module/AndroidManifest.xml out/module/manifest/
cp out/classes.dex out/module/dex/
(cd out/module && zip -qr ../base.zip .)
echo '{"optimizations":{"splitsConfig":{"splitDimension":[{"value":"LANGUAGE","negate":true}]}}}' > out/bundle.json
java -jar "$BUNDLETOOL" build-bundle --modules=out/base.zip --config=out/bundle.json --output="$AAB" --overwrite

KEYSTORE=${KEYSTORE:-$HOME/.android/thumbhop-release.keystore}
KEYSTORE_PASSWORD=${KEYSTORE_PASSWORD:-$(security find-generic-password -a thumbhop -s thumbhop-release-keystore -w)}
export KEYSTORE_PASSWORD
ALIAS=$(keytool -list -keystore "$KEYSTORE" -storepass:env KEYSTORE_PASSWORD | sed -n 's/,.*PrivateKeyEntry.*//p')
jarsigner -keystore "$KEYSTORE" -storepass:env KEYSTORE_PASSWORD "$AAB" "$ALIAS" >/dev/null
java -jar "$BUNDLETOOL" validate --bundle="$AAB" >/dev/null
echo "$AAB is signed and ready for Google Play"
