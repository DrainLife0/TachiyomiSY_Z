# SY-specific file
# Looks for bugs: library search across categories, then random taps with a few seeds.
step() { "$@" || { echo "FAILED: $*"; shot "failed_$1"; screen_text || true; }; }
reset_app() {
    adb shell am force-stop "$package"
    app_write "shared_prefs/${package}_preferences.xml" < "$here/app_preferences.xml"
    adb shell "rm -f $data/databases/tachiyomi.db-wal $data/databases/tachiyomi.db-shm"
    app_write databases/tachiyomi.db < "$out/library.db"
    open_app
    wait_text "Library" 60 > /dev/null
}
library_search() {
    wait_text "Cat Three" || return 1
    tap_text "Cat Two" || return 1
    wait_text "Test Manga B" || return 1
    tap_text "Search" || return 1
    type_text "Manga C"
    wait_text "Test Manga C" || return 1
    shot library_search
    no_text "Cat One" || return 1
    back; back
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
        --ignore-crashes --ignore-timeouts --ignore-security-exceptions 1200 > "$out/monkey_$1.log" 2>&1 || true
    shot "monkey_$1"
    adb logcat -d -b crash > "$out/crash_$1.log"
    echo "Seed $1: $(grep -c "FATAL EXCEPTION" "$out/crash_$1.log") crashes, $(grep -c "NOT RESPONDING" "$out/monkey_$1.log") hangs"
    grep -A12 "FATAL EXCEPTION" "$out/crash_$1.log" | head -60
    return 0
}

step library_search
for seed in 1 2 3 4 5 6; do step random_taps "$seed"; done
adb logcat -d | grep -c "FATAL EXCEPTION" || echo "No crash"
