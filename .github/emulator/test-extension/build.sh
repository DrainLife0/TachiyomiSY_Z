#!/usr/bin/env bash
# SY-specific file
# Rebuilds the two test extensions after a change to TestSource.kt. Changing test_data.json doesn't need it.
# Each run signs with a new key that is thrown away, so the app settings are updated to trust that key.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
repo=$(cd "$here/../../.." && pwd)
sdk=${ANDROID_HOME:-/opt/android-sdk}
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT

cat > "$tmp/include.gradle" <<'GRADLE'
settingsEvaluated { settings ->
    if (settings.rootProject.name == "TachiyomiSY") {
        settings.include(":test-extension")
        settings.project(":test-extension").projectDir = new File(settings.rootDir, ".github/emulator/test-extension")
    }
}
GRADLE
(cd "$repo" && ./gradlew --init-script "$tmp/include.gradle" :test-extension:assembleDebug)

keytool -genkeypair -keystore "$tmp/key.p12" -storepass android -alias test -keyalg RSA -dname CN=Test -validity 20000
for flavor in safe adult; do
    "$sdk/build-tools/36.0.0/apksigner" sign --ks "$tmp/key.p12" --ks-pass pass:android \
        --out "$here/../test-$flavor.apk" "$here/build/outputs/apk/$flavor/debug/test-extension-$flavor-debug.apk"
done
rm -f "$here"/../*.idsig
hash=$(keytool -exportcert -keystore "$tmp/key.p12" -storepass android -alias test | sha256sum | cut -d' ' -f1)
sed -i -E "s/(extension\.all\.test(\.adult)?:1:)[0-9a-f]+/\1$hash/" "$here/../app_preferences.xml"
