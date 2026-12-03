#!/usr/bin/env bash
# Executed by android-emulator-runner on the host after the emulator is ready.
set +e

mkdir -p logs screenshots
TEST_LOG="logs/tests-run${GITHUB_RUN_NUMBER:-local}.log"

gradle --no-daemon --console=plain connectedDebugAndroidTest > "$TEST_LOG" 2>&1
STATUS=$?
cat "$TEST_LOG"

# The instrumentation runner may uninstall the target app after tests.
# Reinstall the debug APK so the screenshot captures Brume, not the launcher.
if [ -f app/build/outputs/apk/debug/app-debug.apk ]; then
    adb install -r app/build/outputs/apk/debug/app-debug.apk
    INSTALL_STATUS=$?
    if [ "$INSTALL_STATUS" -eq 0 ]; then
        adb shell monkey -p com.lh.brume 1
        sleep 15
        adb shell screencap -p /sdcard/brume.png
        adb pull /sdcard/brume.png "screenshots/android10-run${GITHUB_RUN_NUMBER:-local}.png"
    else
        echo "Impossible de réinstaller Brume pour la capture (code $INSTALL_STATUS)." >&2
    fi
else
    echo "APK debug introuvable : capture d'écran ignorée." >&2
fi
adb logcat -d > "logs/logcat-run${GITHUB_RUN_NUMBER:-local}.log"

exit "$STATUS"
