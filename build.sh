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
FONTS=https://raw.githubusercontent.com/google/fonts/d50d12f162efc7bde4ce60f64b03949c56c9f317/ofl
font() { # name in assets, path in google/fonts, SHA-256
 if [ ! -s "assets/$1" ]; then curl -fsSL --retry 5 "$FONTS/$2" -o "assets/$1"; fi
 echo "$3  assets/$1" | sha256sum -c -
}
if [ ! -s assets/Ubuntu.ttf ]; then
 curl -fsSL --retry 5 https://raw.githubusercontent.com/google/fonts/main/ufl/ubuntu/Ubuntu-Regular.ttf -o assets/Ubuntu.ttf
fi
echo '3128df86a31805618436d0ae5651ba4285d0c9de0a39057d025f64ee33bceb64  assets/Ubuntu.ttf' | sha256sum -c -
font Inter.ttf inter/Inter%5Bopsz,wght%5D.ttf 29160a80ff49ddcab2c97711247e08b1fab27a484a329ce8b813d820dc559031
font Inter-OFL.txt inter/OFL.txt 5b9321a4298cfeb6b34354164a1c3afc3db114569984c502b9b35d988fd58c57
font Cousine.ttf cousine/Cousine-Regular.ttf 1da22250675fc4c42fcf3a9736c44bc0570516105331443b663fd5cfbd1412fe
font Cousine-OFL.txt cousine/OFL.txt b81c4d4dc0a9f72c9155e78187316e016e2012a8102468804173dc61468b906d
font Atkinson.ttf atkinsonhyperlegiblenext/AtkinsonHyperlegibleNext%5Bwght%5D.ttf 5a455d1cfa099b601ab70751bb9673e8fe1854dc4500c80e1a220d0d75e31745
font Atkinson-OFL.txt atkinsonhyperlegiblenext/OFL.txt aca6a428580965d2297d1b718042dd427c2a9443ece3b0d02d758e161e0c4030
font Jakarta.ttf plusjakartasans/PlusJakartaSans%5Bwght%5D.ttf 89b3fb38aa0d275d7a731d0d817a4f1622b316b4d7fbdedcf02ee9099ff68bc8
font Jakarta-OFL.txt plusjakartasans/OFL.txt 995c7199cab65954f545996326755daee7b63cc6b42b06c13da1f9502ab08a99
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
