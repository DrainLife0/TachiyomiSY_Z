# SY-specific file
# Opens the sync settings with Google Drive stored as the service, which is hidden.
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


google_drive() {
    sed -i 's|</map>|<int name="sync_service" value="2" /></map>|' "$out/preferences.xml"
    reset_app || return 1
    tap_text "More options" || return 1
    sleep 1; shot library_menu
    screen_text
    back
    tap_text "More" || return 1
    tap_text "Settings" || return 1
    tap_text "Data and storage" || return 1
    for _ in 1 2 3; do scroll down; sleep 1; done
    shot sync_hidden
    screen_text
    no_text "Google Drive" || return 1
    tap_text "Service" || return 1
    sleep 1; shot sync_choices
    screen_text
    no_text "Google Drive" || return 1
    tap_text "SyncYomi" || return 1
    sleep 1
    scroll down
    sleep 1
    wait_text "API key" || return 1
    shot sync_syncyomi
}
step google_drive
adb logcat -d | grep -c "FATAL EXCEPTION" || echo "No crash"
