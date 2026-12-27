#!/usr/bin/env bash
set -euo pipefail

sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
if [[ -z "$sdk" ]]; then
    printf 'ANDROID_HOME or ANDROID_SDK_ROOT is required\n' >&2
    exit 1
fi
evidence=${1:?}
mkdir -p "$evidence"
report_failure() {
    local status=$?
    if (( status == 0 )); then return; fi
    for file in sdk-packages.txt sdk-licenses.txt sdk-install.txt avd-devices.txt avd-create.txt avd-list.txt emulator.log; do
        if [[ -s "$evidence/$file" ]]; then
            local summary
            summary=$(tail -n 12 "$evidence/$file")
            printf '%s:\n%s\n' "$file" "$summary" >&2
            summary=${summary//'%'/'%25'}
            summary=${summary//$'\r'/'%0D'}
            summary=${summary//$'\n'/'%0A'}
            printf '::error::%s: %s\n' "$file" "$summary"
        fi
    done
}
trap report_failure EXIT
sdkmanager="$sdk/cmdline-tools/latest/bin/sdkmanager"
avdmanager="$sdk/cmdline-tools/latest/bin/avdmanager"
if [[ ! -x "$sdkmanager" ]]; then sdkmanager=$(command -v sdkmanager); fi
if [[ ! -x "$avdmanager" ]]; then avdmanager=$(command -v avdmanager); fi
adb="$sdk/platform-tools/adb"
if [[ ! -x "$adb" ]]; then adb=$(command -v adb); fi

"$sdkmanager" --list --include_obsolete > "$evidence/sdk-packages.txt" 2>&1
image=''
for api in android-37 android-37.0; do
    for target in google_apis google_apis_ps16k default; do
        candidate="system-images;$api;$target;x86_64"
        if awk -F '|' -v package="$candidate" '{ gsub(/^[ \t]+|[ \t]+$/, "", $1); if ($1 == package) found=1 } END { exit !found }' "$evidence/sdk-packages.txt"; then
            image=$candidate
            break 2
        fi
    done
done
if [[ -z "$image" ]]; then
    printf 'No stable Android 17 (API 37) x86_64 system image found.\n' >&2
    printf '::error::No stable Android 17 (API 37) x86_64 system image found.\n'
    grep -i 'system-images;android-37' "$evidence/sdk-packages.txt" >&2 || true
    exit 1
fi
printf 'Android 17 system image: %s\n' "$image" | tee "$evidence/emulator-image.txt"
printf 'y\n%.0s' {1..100} | "$sdkmanager" --licenses > "$evidence/sdk-licenses.txt" 2>&1
"$sdkmanager" "$image" > "$evidence/sdk-install.txt" 2>&1

export ANDROID_AVD_HOME="$HOME/.android/avd"
mkdir -p "$ANDROID_AVD_HOME"
"$avdmanager" list device > "$evidence/avd-devices.txt" 2>&1
profile=''
for candidate in pixel_11_pro_xl pixel_10_pro_xl pixel_9_pro_xl pixel_8_pro pixel; do
    if grep -Eq "id: [0-9]+ or \"$candidate\"" "$evidence/avd-devices.txt"; then profile=$candidate; break; fi
done
if [[ -z "$profile" ]]; then
    profile=$(sed -nE 's/.*id: [0-9]+ or "([^"]+)".*/\1/p' "$evidence/avd-devices.txt" | grep -E '^pixel' | head -n1 || true)
fi
avd_path="$ANDROID_AVD_HOME/ilham-android17.avd"
avd_args=(create avd --name ilham-android17 --package "$image" --path "$avd_path" --force)
if [[ -n "$profile" ]]; then avd_args+=(--device "$profile"); fi
printf 'AVD profile: %s\n' "${profile:-default}" | tee "$evidence/emulator-profile.txt"
printf 'no\n' | "$avdmanager" "${avd_args[@]}" > "$evidence/avd-create.txt" 2>&1
if [[ ! -f "$ANDROID_AVD_HOME/ilham-android17.ini" && -f "$avd_path/config.ini" ]]; then
    printf 'path=%s\npath.rel=avd/ilham-android17.avd\ntarget=android-37\n' "$avd_path" > "$ANDROID_AVD_HOME/ilham-android17.ini"
fi
"$avdmanager" list avd > "$evidence/avd-list.txt" 2>&1
if [[ ! -f "$ANDROID_AVD_HOME/ilham-android17.ini" || ! -f "$avd_path/config.ini" ]]; then
    printf '::error::AVD creation did not produce an ini/config for ilham-android17.\n'
    cat "$evidence/avd-create.txt" "$evidence/avd-list.txt" >&2
    exit 1
fi

accel=off
if [[ -e /dev/kvm ]]; then
    sudo chmod 666 /dev/kvm
    accel=on
fi
printf 'Emulator acceleration: %s\n' "$accel" | tee "$evidence/emulator-acceleration.txt"
nohup "$sdk/emulator/emulator" -avd ilham-android17 -port 5554 -no-window -no-audio -no-boot-anim \
    -gpu swiftshader_indirect -camera-back none -camera-front none -no-snapshot -wipe-data \
    -memory 2048 -cores 2 -accel "$accel" > "$evidence/emulator.log" 2>&1 < /dev/null &
emulator_pid=$!
printf '%s\n' "$emulator_pid" > "$evidence/emulator.pid"
"$adb" start-server
booted=false
for ((attempt=0; attempt<100; attempt++)); do
    if ! kill -0 "$emulator_pid" 2>/dev/null; then
        printf 'Emulator exited before boot.\n' >&2
        tail -n 80 "$evidence/emulator.log" >&2
        exit 1
    fi
    if [[ $("$adb" -s emulator-5554 shell getprop sys.boot_completed 2>/dev/null | tr -d '\r') == 1 ]]; then
        booted=true
        break
    fi
    sleep 5
done
if [[ "$booted" != true ]]; then
    printf 'Emulator did not finish booting.\n' >&2
    tail -n 80 "$evidence/emulator.log" >&2
    exit 1
fi
sdk_level=$("$adb" -s emulator-5554 shell getprop ro.build.version.sdk | tr -d '\r')
release=$("$adb" -s emulator-5554 shell getprop ro.build.version.release | tr -d '\r')
printf 'Android release: %s; SDK: %s\n' "$release" "$sdk_level" | tee "$evidence/emulator-version.txt"
if [[ "$sdk_level" != 37 || "$release" != 17* ]]; then
    printf 'Expected Android 17 / API 37; got %s / %s\n' "$release" "$sdk_level" >&2
    exit 1
fi
"$adb" -s emulator-5554 shell settings put global window_animation_scale 0
"$adb" -s emulator-5554 shell settings put global transition_animation_scale 0
"$adb" -s emulator-5554 shell settings put global animator_duration_scale 0
"$adb" -s emulator-5554 shell input keyevent 82
