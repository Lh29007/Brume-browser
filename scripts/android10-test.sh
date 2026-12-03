#!/usr/bin/env bash
# Executed by android-emulator-runner on the host after the emulator is ready.
set +e

mkdir -p logs screenshots
TEST_LOG="logs/tests-run${GITHUB_RUN_NUMBER:-local}.log"

gradle --no-daemon --console=plain connectedDebugAndroidTest > "$TEST_LOG" 2>&1
STATUS=$?
cat "$TEST_LOG"

# Capture the screen and logcat even when the instrumentation tests fail.
adb shell am start -n com.lh.brume/.MainActivity
sleep 15
adb shell screencap -p /sdcard/brume.png
adb pull /sdcard/brume.png "screenshots/android10-run${GITHUB_RUN_NUMBER:-local}.png"
adb logcat -d > "logs/logcat-run${GITHUB_RUN_NUMBER:-local}.log"

exit "$STATUS"
