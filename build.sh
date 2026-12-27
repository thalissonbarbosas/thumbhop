#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}
TOOLS=$SDK/build-tools/36.0.0
JAR=$SDK/platforms/android-36/android.jar
rm -rf out && mkdir -p out/classes
"$TOOLS/aapt2" compile --dir res -o out/res.zip
"$TOOLS/aapt2" link --java out/gen -o out/base.apk -I "$JAR" --manifest AndroidManifest.xml out/res.zip
javac -Xlint:all,-options,-classfile,-serial --release 17 -cp "$JAR" -d out/classes $(find src out/gen -name '*.java')
java -cp out/classes dev.thalisson.thumbhop.KeyGrid
java -cp out/classes dev.thalisson.thumbhop.Version
"$TOOLS/d8" --min-api 34 --lib "$JAR" --output out $(find out/classes -name '*.class')
(cd out && zip -qj base.apk classes.dex)
"$TOOLS/zipalign" -f 4 out/base.apk out/aligned.apk
if [ -n "${KEYSTORE:-}" ]; then
    "$TOOLS/apksigner" sign --ks "$KEYSTORE" --ks-pass env:KEYSTORE_PASSWORD --out out/ThumbHop.apk out/aligned.apk
else
    "$TOOLS/apksigner" sign --ks ~/.android/debug.keystore --ks-pass pass:android --out out/ThumbHop.apk out/aligned.apk
fi
ls -l out/ThumbHop.apk
