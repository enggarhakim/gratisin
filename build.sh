#!/bin/bash
set -eu
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-$HOME/Android/Sdk}
BT=${BT:-$SDK/build-tools/34.0.0}
: "${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to the Android NDK r27c directory}"
NDK_BIN="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin"
for abi in arm64-v8a armeabi-v7a x86_64; do
 case "$abi" in
 arm64-v8a) triple=aarch64-linux-android; compiler=aarch64-linux-android;;
 armeabi-v7a) triple=armv7-linux-androideabi; compiler=armv7a-linux-androideabi;;
 x86_64) triple=x86_64-linux-android; compiler=x86_64-linux-android;;
 esac
 mkdir -p "build/lib/$abi"
 export "CARGO_TARGET_$(echo "$triple" | tr 'a-z-' 'A-Z_')_LINKER=$NDK_BIN/${compiler}23-clang"
 RUSTFLAGS="-C link-arg=-Wl,-z,max-page-size=16384" cargo build --locked --release --target "$triple"
 cp "target/$triple/release/libgratisin.so" "build/lib/$abi/"
done
if [ ! -s assets/Ubuntu.ttf ]; then
 curl -fsSL https://raw.githubusercontent.com/google/fonts/main/ufl/ubuntu/Ubuntu-Regular.ttf -o assets/Ubuntu.ttf
fi
echo '3128df86a31805618436d0ae5651ba4285d0c9de0a39057d025f64ee33bceb64  assets/Ubuntu.ttf' | sha256sum -c -
cp UFL.txt assets/
rm -rf build/classes
JAR=${JAR:-$SDK/platforms/android-34/android.jar}
mkdir -p build/classes
"$BT/aapt" package -f -M AndroidManifest.xml -S res -A assets -I "$JAR" -F build/base.apk
if [ -n "${ECJ:-}" ]; then
 java -jar "$ECJ" -proc:none -1.8 -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" -d build/classes src/*.java
else
 javac -source 8 -target 8 -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" -d build/classes src/*.java
fi
"$BT/d8" --min-api 23 --lib "$JAR" --output build build/classes/id/freegames/app/*.class
(cd build && zip -q base.apk classes.dex lib/*/*.so)
"$BT/zipalign" -f 4 build/base.apk build/aligned.apk
if [ ! -e build/test.jks ]; then
 keytool -genkeypair -alias test -keystore build/test.jks -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 3650 -dname CN=FreegamesTest
fi
"$BT/apksigner" sign --ks build/test.jks --ks-pass pass:android --out gratisin.apk build/aligned.apk
"$BT/apksigner" verify --verbose gratisin.apk
