#!/bin/bash
set -eu
cd "$(dirname "$0")"
: "${JAVA_HOME:?Set JAVA_HOME to JDK 17}"
export PATH="$JAVA_HOME/bin:$PATH"
bt="${BT:-$HOME/Library/Android/sdk/build-tools/35.0.1}"
sdk="${SDK_JAR:-$HOME/Library/Android/sdk/platforms/android-35/android.jar}"
keys="${KEY_DIR:-$HOME/.musebridge}"
mkdir -p "$keys"
out=$(mktemp -d)
javac -source 8 -target 8 -classpath "$sdk" -d "$out" *.java
"$bt/d8" --lib "$sdk" --min-api 29 --output "$out" "$out"/local/musebridge/*.class
"$bt/aapt2" link -I "$sdk" --manifest AndroidManifest.xml -o "$out/base.apk"
zip -qj "$out/base.apk" "$out/classes.dex"
"$bt/zipalign" -f 4 "$out/base.apk" "$out/aligned.apk"
if [ ! -f "$keys/local.jks" ];then
 umask 077
 openssl rand -hex 24 > "$keys/pass"
 keytool -genkeypair -keystore "$keys/local.jks" -storepass:file "$keys/pass" -alias bridge -keyalg RSA -validity 5000 -dname CN=LocalMuseBridge
fi
"$bt/apksigner" sign --ks "$keys/local.jks" --ks-pass "file:$keys/pass" --v4-signing-enabled false --out ../MuseBridge.apk "$out/aligned.apk"
"$bt/apksigner" verify ../MuseBridge.apk
"$bt/aapt2" dump permissions ../MuseBridge.apk
