#!/usr/bin/env bash
# The rexc-bench emulator on the M4: a headless Pixel 6 (API 35, Play image) for UI checks and
# benchmarks, so neither touches a phone.
#   scripts/m4-emulator.sh start          # boot it if it isn't running, then unlock
#   scripts/m4-emulator.sh unlock         # wake and get past the lock screen (PIN 1234 when one is set)
#   scripts/m4-emulator.sh adb shell getprop ro.build.version.sdk
#   scripts/m4-emulator.sh stop
# One-time setup on the M4: sdkmanager "system-images;android-35;google_apis_playstore;arm64-v8a"
# and avdmanager create avd -n rexc-bench -k <that image> -d pixel_6.
set -euo pipefail
HOST=${M4_HOST:-m4}
AVD=${AVD:-rexc-bench}
PIN=1234
# A fixed console port, so commands reach this emulator and never another one running on the M4.
PORT=${PORT:-5560}
SERIAL=emulator-$PORT

remote() {
  # shellcheck disable=SC2029
  ssh "$HOST" "export ANDROID_HOME=\$HOME/Library/Android/sdk; export PATH=\$ANDROID_HOME/platform-tools:\$ANDROID_HOME/emulator:\$PATH ANDROID_SERIAL=$SERIAL; $*"
}

unlock() {
  remote "adb shell input keyevent KEYCODE_WAKEUP; adb shell wm dismiss-keyguard; sleep 1
    if adb shell dumpsys window | grep -q 'mDreamingLockscreen=true\|isKeyguardShowing=true'; then
      adb shell input text $PIN; adb shell input keyevent KEYCODE_ENTER
    fi"
}

case "${1:-}" in
  start)
    remote "adb devices | grep -q '^$SERIAL' || (nohup emulator -avd $AVD -port $PORT -no-window -no-audio -no-boot-anim -no-snapshot-save -gpu host > /tmp/$AVD.log 2>&1 &)"
    remote "adb wait-for-device; until [ \"\$(adb shell getprop sys.boot_completed | tr -d '\r')\" = 1 ]; do sleep 2; done"
    unlock
    ;;
  unlock) unlock ;;
  stop) remote "adb emu kill" ;;
  adb)
    shift
    remote "adb $(printf '%q ' "$@")"
    ;;
  *)
    echo "usage: $0 start|unlock|stop|adb ARGS..." >&2
    exit 2
    ;;
esac
