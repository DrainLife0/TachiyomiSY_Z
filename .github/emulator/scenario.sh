# SY-specific file
# Looks for bugs: library search across categories, then random taps with a few seeds.
step() { "$@" || { echo "FAILED: $*"; shot "failed_$1"; screen_text || true; }; }
adb exec-out "cat $data/shared_prefs/${package}_preferences.xml" > "$out/preferences.xml"
reset_app() {
    adb shell am force-stop "$package"
    # Those saved by the app, which would otherwise think it was updated and show what's new
    app_write "shared_prefs/${package}_preferences.xml" < "$out/preferences.xml"
    adb shell "rm -f $data/databases/tachiyomi.db-wal $data/databases/tachiyomi.db-shm"
    app_write databases/tachiyomi.db < "$out/library.db"
    open_app
    wait_text "Library" 60 > /dev/null
}
library_search() {
    reset_app || return 1
    wait_text "Cat Three" || return 1
    tap_text "Cat Two" || return 1
    wait_text "Test Manga B" || return 1
    tap_text "Search" || return 1
    type_text "Manga C"
    wait_text "Test Manga C" || return 1
    shot library_search
    no_text "Cat One" || return 1
    back
    sleep 1
    shot library_after_search
    screen_text
    wait_text "Test Manga C" || return 1
    wait_text "Cat One" || return 1
}
random_taps() {
    reset_app || return 1
    adb logcat -c -b crash
    adb shell monkey -p "$package" -s "$1" --throttle 40 --pct-syskeys 0 --pct-majornav 5 \
        --ignore-crashes --ignore-timeouts --ignore-security-exceptions 3000 > "$out/monkey_$1.log" 2>&1 || true
    shot "monkey_$1"
    adb logcat -d -b crash > "$out/crash_$1.log"
    echo "Seed $1: $(grep -c "FATAL EXCEPTION" "$out/crash_$1.log") crashes, $(grep -c "NOT RESPONDING" "$out/monkey_$1.log") hangs"
    grep -A12 "FATAL EXCEPTION" "$out/crash_$1.log" | head -60
    return 0
}

# Test Manga A is found in Test Stored, whose chapters are already known but can't be loaded to migrate to it.
failed_migration() {
    reset_app || return 1
    tap_text "Browse" || return 1
    tap_text "Migrate" || return 1
    wait_text "Last read" 3 || true
    tap_text "Test Library" || return 1
    tap_text "Test Manga A" || return 1
    tap_text "Test Manga B" || return 1
    sleep 2; adb shell input tap 870 2217
    wait_text "Test Stored" || return 1
    sleep 1; adb shell input tap 870 2217
    sleep 3; adb shell input tap 540 2250
    wait_text "Migration (2/2)" 60 || return 1
    wait_text "Test Stored" || return 1
    shot migration_list
    # The menu of the first entry has no description
    local y
    for y in 640 740 540 840; do
        adb shell input tap 1030 "$y"
        sleep 1
        no_text "Migrate now" || break
    done
    tap_text "Migrate now" 5 || return 1
    sleep 1
    shot migrate_now_failed
    sleep 3
    wait_text "Test Stored" 5 || return 1
    tap_text "Migrate" || return 1
    shot migrate_all_dialog
    tap_text "Migrate" || return 1
    sleep 1.5
    shot migrate_all_failed
    wait_text "Migration (1/1)" || return 1
    wait_text "Test Stored" || return 1
    no_text "Test Manga B" || return 1
    screen_text
}
outdated_browse() {
    reset_app || return 1
    tap_text "Browse" || return 1
    for _ in 1 2 3; do no_text "Test Removed" || break; scroll down; done
    tap_text "Test Removed" || return 1
    sleep 3
    shot outdated_source
    screen_text
    tap_text "Browse" || return 1
    wait_text "compatible" || return 1
    shot outdated_browse
}

sync_settings() {
    sed -i 's|</map>|<int name="sync_service" value="1" /></map>|' "$out/preferences.xml"
    reset_app || return 1
    tap_text "More" || return 1
    tap_text "Settings" || return 1
    tap_text "Data and storage" || return 1
    for _ in 1 2 3; do no_text "API key" || break; scroll down; sleep 1; done
    wait_text "API key" || return 1
    shot sync_settings
    no_text "Scan a QR code" || return 1
    tap_text "API key" || return 1
    sleep 1
    dump
    local field
    field=$(python3 -c "
import re, sys
b = re.search(r'class=\"android.widget.EditText\".*?bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]', open(sys.argv[1]).read()).groups()
l, t, r, b = map(int, b)
print((l + r) // 2, (t + b) // 2)" "$out/ui.xml") || return 1
    # shellcheck disable=SC2086
    adb shell input tap $field
    type_text " testkey1 "
    shot api_key_typed
    tap_text "OK" || return 1
    sleep 2
    shot api_key_saved
    adb exec-out "cat $data/shared_prefs/${package}_preferences.xml" | grep sync_client_api_key || return 1
}
camera() {
    ! adb shell dumpsys package "$package" | grep -i "camera" && echo "No camera permission"
}

step camera
step library_search
step sync_settings
adb logcat -d | grep -c "FATAL EXCEPTION" || echo "No crash"
