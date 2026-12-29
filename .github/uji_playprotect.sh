#!/bin/bash
# Memasang APK di emulator yang punya Google Play, dengan pemeriksaan Play Protect menyala.
# Gagal kalau Play Protect memblokir APK-nya, atau kalau pemeriksaannya ternyata tidak berjalan.
set -u
sudo chmod 666 /dev/kvm
export ANDROID_AVD_HOME="$RUNNER_TEMP/avd-play" PATH="$ANDROID_HOME/platform-tools:$PATH"
mkdir -p "$ANDROID_AVD_HOME"
image='system-images;android-35;google_apis_playstore;x86_64'
yes 2> /dev/null | "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" emulator platform-tools "$image" > /dev/null
echo no | "$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager" create avd -n play -k "$image" -d pixel_5 --force
"$ANDROID_HOME/emulator/emulator" -avd play -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 4096 -cores 4 > /dev/null 2>&1 &
for _ in $(seq 90); do
 [ "$(timeout 10 adb shell getprop sys.boot_completed 2> /dev/null | tr -d '\r')" = 1 ] && break
 sleep 5
done
adb shell settings put global package_verifier_enable 1
adb shell settings put global package_verifier_user_consent 1
adb shell settings put global verifier_verify_adb_installs 1
# Layanan Google baru siap beberapa menit setelah emulator menyala.
sleep 240
adb logcat -c
timeout 180 adb install "$1"
hasil=$?
adb logcat -d | grep -E 'VerifyApps: Verification package=|verification result' | tee periksa.txt
adb emu kill > /dev/null
grep -q 'Verification package=' periksa.txt || { echo '::error::Play Protect tidak memeriksa APK ini. Coba jalankan lagi.'; exit 1; }
[ "$hasil" = 0 ] || { echo '::error::Play Protect memblokir APK ini.'; exit 1; }
echo 'Play Protect mengizinkan APK ini.'
