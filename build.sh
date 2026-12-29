#!/bin/bash
# Membuat gratisin.apk yang sudah diperkecil dan ditandatangani. KEYSTORE dan KEYSTORE_PASSWORD menentukan kuncinya.
set -eu
cd "$(dirname "$0")"
BT=${BT:-${ANDROID_HOME:-$HOME/Android/Sdk}/build-tools/35.0.0}
KEYSTORE=${KEYSTORE:-build/test.jks}
export KEYSTORE_PASSWORD=${KEYSTORE_PASSWORD:-android}
"${GRADLE:-gradle}" --no-daemon -q assembleRelease
if [ ! -e "$KEYSTORE" ]; then
 keytool -genkeypair -alias test -keystore "$KEYSTORE" -storepass "$KEYSTORE_PASSWORD" -keypass "$KEYSTORE_PASSWORD" -keyalg RSA -keysize 2048 -validity 3650 -dname CN=GratisinTest
fi
"$BT/zipalign" -f -P 16 4 build/outputs/apk/release/gratisin-release-unsigned.apk build/aligned.apk
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass env:KEYSTORE_PASSWORD --out gratisin.apk build/aligned.apk
"$BT/apksigner" verify --verbose gratisin.apk
extra=$("$BT/aapt2" dump permissions gratisin.apk | sed -n "s/^uses-permission: name='\([^']*\)'.*/\1/p" |
 grep -vxE 'android\.permission\.(INTERNET|POST_NOTIFICATIONS|RECEIVE_BOOT_COMPLETED|ACCESS_NETWORK_STATE|REQUEST_INSTALL_PACKAGES)|id\.nggr\.gratisin\.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION' || true)
if [ -n "$extra" ]; then echo "::error::Izin yang tidak diharapkan: $extra"; exit 1; fi
