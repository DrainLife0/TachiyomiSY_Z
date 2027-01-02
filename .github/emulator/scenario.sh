# SY-specific file
# Searches the library in several ways and prints the categories that stay displayed.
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

# tabs <case>: prints the tabs, with the number of results of each
tabs() {
    sleep 1.5
    shot "$1"
    echo "CASE $1: $(screen_text | sed '/^More$/,$d' | grep -A1 -E "^(Default|Cat .*|Test .*\(EN\)|Ongoing|Ungrouped|Unknown|No results found|No match.*)$" | grep -v "^--$" | tr '\n' '|')"
}
search() {
    tap_text "Search" || return 1
    sleep 0.5
    type_text "$1"
}
with_setting() {
    cp "$out/preferences.xml" "$out/preferences.saved"
    sed -i "s|</map>|$1</map>|" "$out/preferences.xml"
    reset_app
    cp "$out/preferences.saved" "$out/preferences.xml"
}
library_search() {
    reset_app; tabs no_search
    search "Manga C"; tabs one_category
    adb shell input keyevent ENTER; tabs one_category_submitted
    tap_text "Test Manga C"; sleep 2; back; sleep 1; tabs after_opening_manga
    tap_text "Updates"; sleep 1; tap_text "Library"; tabs after_other_tab
    reset_app; search "manga c"; tabs lowercase
    reset_app; search "Manga A"; tabs two_categories
    reset_app; search "zzz"; tabs nothing
    reset_app; search "Manga Cx"; tabs typo
    adb shell input keyevent DEL; tabs typo_fixed
    reset_app; search "Author"; tabs author
    reset_app; tap_text "Cat Two"; sleep 1; search "Manga C"; tabs from_another_category
    with_setting '<string name="pref_filter_library_unread_v2">ENABLED_IS</string>'; tabs unread_no_search
    search "Manga C"; tabs unread_one_category
    with_setting '<string name="pref_filter_library_unread_v2">ENABLED_IS</string>'; search "Manga B"; tabs unread_nothing
    with_setting '<int name="group_library_by" value="1" />'; tabs by_source_no_search
    search "Manga C"; tabs by_source
    with_setting '<int name="group_library_by" value="2" />'; search "Manga C"; tabs by_status
    with_setting '<int name="group_library_by" value="4" />'; search "Manga C"; tabs ungrouped
    with_setting '<boolean name="display_category_tabs" value="false" />'; search "Manga C"; tabs hidden_tabs
}
step library_search
adb logcat -d | grep -c "FATAL EXCEPTION" || echo "No crash"
