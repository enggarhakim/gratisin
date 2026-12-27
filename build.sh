#!/bin/bash
set -eu
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-$HOME/Android/Sdk}
BT=${BT:-$SDK/build-tools/34.0.0}
JAR=${JAR:-$SDK/platforms/android-34/android.jar}
mkdir -p build/classes
"$BT/aapt" package -f -M AndroidManifest.xml -S res -A assets -I "$JAR" -F build/base.apk
if [ -n "${ECJ:-}" ]; then
 java -jar "$ECJ" -proc:none -1.8 -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" -d build/classes src/*.java
else
 javac -source 8 -target 8 -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" -d build/classes src/*.java
fi
"$BT/d8" --min-api 23 --lib "$JAR" --output build build/classes/id/freegames/app/*.class
(cd build && zip -q base.apk classes.dex)
"$BT/zipalign" -f 4 build/base.apk build/aligned.apk
if [ ! -e build/test.jks ]; then
 keytool -genkeypair -alias test -keystore build/test.jks -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 3650 -dname CN=FreegamesTest
fi
"$BT/apksigner" sign --ks build/test.jks --ks-pass pass:android --out freegames.apk build/aligned.apk
"$BT/apksigner" verify --verbose freegames.apk
