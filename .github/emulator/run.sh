#!/usr/bin/env bash
# SY-specific file
# Opens the app in an emulator with test settings, sources and library, then runs scenario.sh.
# Usage: run.sh prepare                            downloads the emulator
#        run.sh <apk> <on|off> <output dir>        on: fast, needs KVM. off: works anywhere, about 20 times slower
# Settings: ANIMATIONS=on keeps animations, LIBRARY=off starts with an empty library
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
package=eu.kanade.tachiyomi.sy.z
data=/data/data/$package
# Android 10, with the file picker that ATD images lack
image="system-images;android-29;default;x86_64"
sdk=${ANDROID_HOME:-/opt/android-sdk}
bin="$sdk/cmdline-tools/latest/bin"

# avdmanager and the emulator disagree on the default location on GitHub's machines.
export ANDROID_AVD_HOME="$HOME/.android/avd"

prepare() {
    mkdir -p "$ANDROID_AVD_HOME"
    [ -d "$ANDROID_AVD_HOME/test.avd" ] && return
    "$bin/sdkmanager" --install platform-tools emulator "$image" < <(yes 2> /dev/null) > /tmp/sdkmanager.log 2>&1 || {
        tail -20 /tmp/sdkmanager.log
        return 1
    }
    echo no | "$bin/avdmanager" create avd --force --name test --package "$image" --device pixel_5 > /dev/null
}
# Another run may still be downloading in the background.
exec 9> /tmp/emulator-prepare.lock
flock 9
prepare
exec 9>&-
[ "$1" = prepare ] && exit

apk=$1
accel=$2
out=$3
mkdir -p "$out"
adb() { "$sdk/platform-tools/adb" "$@"; }

record() {
    echo "| $1 | $2 |" | tee -a "$out/timings.md"
}
seconds_since() {
    awk -v start="$1" -v end="$(date +%s.%N)" 'BEGIN { printf "%.1f s", end - start }'
}
printf '| Step (acceleration %s) | Time |\n| --- | --- |\n' "$accel" | tee "$out/timings.md"

slow=$([ "$accel" = on ] && echo 1 || echo 10)
dump() {
    adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1 && adb pull /sdcard/ui.xml "$out/ui.xml" > /dev/null 2>&1
}
screen_text() { dump && python3 "$here/ui.py" text "$out/ui.xml"; }
# wait_text <text> [seconds]: waits until a text or an icon description is on screen and prints its position
wait_text() {
    local deadline=$((SECONDS + ${2:-20} * slow))
    until dump && python3 "$here/ui.py" center "$out/ui.xml" "$1"; do
        if [ "$SECONDS" -gt "$deadline" ]; then
            echo "Not on screen: $1. Instead:" >&2
            python3 "$here/ui.py" text "$out/ui.xml" >&2
            return 1
        fi
    done
}
no_text() { dump && ! python3 "$here/ui.py" center "$out/ui.xml" "$1" > /dev/null; }
tap_text() {
    local position
    position=$(wait_text "$@") || return 1
    # shellcheck disable=SC2086
    adb shell input tap $position
}
# One letter at a time, the app misses some when they all arrive at once.
type_text() {
    local i letter
    for ((i = 0; i < ${#1}; i++)); do
        letter=${1:i:1}
        adb shell input text "'${letter/ /%s}'"
    done
}
back() { adb shell input keyevent BACK; }
# scroll <down|up>: moves through a list by about half a screen
scroll() { if [ "$1" = down ]; then adb shell input swipe 540 1700 540 700 500; else adb shell input swipe 540 700 540 1700 500; fi; }
shot() { adb exec-out screencap -p > "$out/$1.png"; }

# The emulator refuses to run an x86_64 image without KVM unless this is set.
[ "$accel" = on ] || export ANDROID_I_WANT_MY_TCG=yes
start=$(date +%s.%N)
# mainkeys removes the navigation bar: uiautomator gives no position to what is drawn behind it, such as the app's tabs.
"$sdk/emulator/emulator" -avd test -accel "$accel" -no-window -no-audio -no-boot-anim -no-snapshot -wipe-data \
    -prop qemu.hw.mainkeys=1 \
    -gpu swiftshader_indirect -cores 4 -memory 4096 > "$out/emulator.log" 2>&1 &
emulator_pid=$!
on_exit() {
    shot end || true
    adb logcat -d > "$out/logcat.log" || true
    adb logcat -d -b crash | head -40 || true
    adb emu kill > /dev/null 2>&1 || kill "$emulator_pid" 2> /dev/null || true
}
trap on_exit EXIT

wait_boot() {
    until [ "$(adb shell getprop sys.boot_completed 2> /dev/null | tr -d '\r')" = 1 ]; do
        kill -0 "$emulator_pid" || {
            tail -30 "$out/emulator.log"
            exit 1
        }
        sleep 1
    done
}
wait_boot
record "Boot" "$(seconds_since "$start")"

# ATD images ship with app drawing disabled, which leaves screenshots black.
# adb can drop the connection for a moment right after a fast boot.
for _ in $(seq 20); do
    adb root > /dev/null 2>&1 || true
    adb wait-for-device
    [ "$(adb shell id -u 2> /dev/null | tr -d '\r')" = 0 ] && break
    sleep 1
done
adb shell setprop debug.hwui.drawing_enabled 1
if [ "${ANIMATIONS:-off}" != on ]; then
    for scale in window_animation_scale transition_animation_scale animator_duration_scale; do
        adb shell settings put global "$scale" 0
    done
fi

start=$(date +%s.%N)
for file in "$apk" "$here/test-safe.apk" "$here/test-adult.apk"; do
    adb install -r "$file" > /dev/null
done
# The published build can't be debugged, so its files are written as root and then given back to it.
app_write() {
    adb shell "cd $data && mkdir -p $(dirname "$1") && cat > $1 && chown -R \$(stat -c %u:%g .) $(dirname "$1") && restorecon -RF $data"
}
open_app() { adb shell am start -n "$package/eu.kanade.tachiyomi.ui.main.MainActivity" > /dev/null; }

app_write "shared_prefs/${package}_preferences.xml" < "$here/app_preferences.xml"
app_write files/test_data.json < "$here/test_data.json"
record "Install app and test sources" "$(seconds_since "$start")"

start=$(date +%s.%N)
open_app
wait_text "Library" 90 > /dev/null
record "First opening" "$(seconds_since "$start")"

if [ "${LIBRARY:-on}" = on ]; then
    # The app creates its own database, so the library always matches the version being tested.
    start=$(date +%s.%N)
    adb shell am force-stop "$package"
    database=databases/tachiyomi.db
    for suffix in "" -wal; do
        adb exec-out "cat $data/$database$suffix" > "$out/library.db$suffix"
    done
    python3 "$here/seed_library.py" "$out/library.db" "$here/test_data.json"
    adb shell "cd $data && rm -f $database-wal $database-shm"
    app_write "$database" < "$out/library.db"
    open_app
    wait_text "Test Manga A" 60 > /dev/null
    record "Add the library and open again" "$(seconds_since "$start")"
fi

start=$(date +%s.%N)
# shellcheck source=/dev/null
. "$here/scenario.sh"
record "Scenario" "$(seconds_since "$start")"
