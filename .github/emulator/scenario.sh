# SY-specific file
# Saves pictures, picks a folder and downloads a chapter on Android 10, without the storage permission.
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
permissions() {
    adb shell getprop ro.build.version.release
    adb shell dumpsys package "$package" > "$out/package.txt"
    grep -E "minSdk|legacy" "$out/package.txt" || true
    ! grep -iE "EXTERNAL_STORAGE|permission.CAMERA" "$out/package.txt"
}
open_manga() {
    reset_app || return 1
    tap_text "Test Manga A" || return 1
    wait_text "50 chapters" 20 || true
}
save_cover() {
    open_manga || return 1
    tap_text "Cover" || return 1
    sleep 2
    tap_text "Save" || return 1
    sleep 1
    shot cover_saved
    sleep 2
    adb shell find /sdcard/Pictures -type f | grep . || return 1
}
save_page() {
    open_manga || return 1
    tap_text "Chapter 50" || return 1
    sleep 5
    shot reader
    adb shell input swipe 540 1100 540 1100 1200
    sleep 1
    shot page_menu
    tap_text "Save" || return 1
    sleep 1
    shot page_saved
    sleep 2
    [ "$(adb shell find /sdcard/Pictures -type f | tee /dev/stderr | wc -l)" -ge 1 ] || return 1
}
# Picks a folder as on a first opening, then downloads a chapter to it
pick_folder() {
    reset_app || return 1
    adb shell mkdir -p /sdcard/TestFolder
    tap_text "More" || return 1
    tap_text "Settings" || return 1
    tap_text "Data and storage" || return 1
    shot storage_before
    tap_text "Storage location" || return 1
    sleep 3
    shot picker
    screen_text
    if no_text "TestFolder"; then
        tap_text "More options" 5 || return 1
        sleep 1
        screen_text
        tap_text "Show internal storage" 3 || back
        sleep 1
        tap_text "Show roots" 5 || return 1
        sleep 1
        shot picker_roots
        screen_text
        tap_text "Android SDK" 5 || tap_text "AOSP" 5 || return 1
        sleep 2
    fi
    for _ in 1 2 3; do no_text "TestFolder" || break; scroll down; done
    tap_text "TestFolder" 5 || return 1
    sleep 2
    shot picker_folder
    tap_text "ALLOW ACCESS" 5 || tap_text "Allow access" 5 || tap_text "USE THIS FOLDER" 5 || return 1
    sleep 2
    screen_text
    tap_text "ALLOW" 3 || tap_text "Allow" 3 || true
    sleep 3
    shot storage_after
    adb shell ls -R /sdcard/TestFolder
}
download_chapter() {
    adb shell am force-stop "$package"
    open_app
    tap_text "Test Manga A" 60 || return 1
    sleep 2
    shot manga
    tap_text "Download" || return 1
    sleep 1
    shot download_menu
    screen_text
    tap_text "Next chapter" 3 || true
    sleep 15
    shot downloaded
    adb shell find /sdcard/TestFolder -type f | grep downloads || return 1
}

# The app is built without the key that Google Drive needs
google_drive() {
    sed -i 's|</map>|<int name="sync_service" value="2" /></map>|' "$out/preferences.xml"
    reset_app || return 1
    adb logcat -c -b crash
    tap_text "More" || return 1
    tap_text "Settings" || return 1
    tap_text "Data and storage" || return 1
    for _ in 1 2 3; do no_text "Sign in" || break; scroll down; sleep 1; done
    tap_text "Sign in" || return 1
    sleep 1
    shot google_drive_sign_in
    sleep 2
    adb logcat -d -b crash | head -30
    no_text "Sign in" && return 1
    for _ in 1 2 3; do no_text "Sync now" || break; scroll down; sleep 1; done
    tap_text "Sync now" || return 1
    sleep 5
    adb shell dumpsys notification --noredact | grep -E "android.(title|text|bigText)=" | sort -u
    [ -z "$(adb logcat -d -b crash)" ]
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

step permissions
step save_page
step google_drive
sed -i 's|<int name="sync_service" value="2" />||' "$out/preferences.xml"
for seed in 31 32; do step random_taps "$seed"; done
adb logcat -d | grep -c "FATAL EXCEPTION" || echo "No crash"
