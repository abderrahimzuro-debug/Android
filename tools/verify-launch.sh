#!/usr/bin/env bash
set -euo pipefail

serial=${1:?ADB serial required}
apk=${2:?APK path required}
evidence=${3:?Evidence directory required}
expected_sdk=${4:-}
mkdir -p "$evidence"

adb_cmd() { adb -s "$serial" "$@"; }
crash_detected() { grep -Eq 'FATAL EXCEPTION|IlhamCrash|Process: dz\.oran\.ilham' "$evidence/logcat.txt"; }
process_alive() {
    adb_cmd shell pidof dz.oran.ilham 2>/dev/null | tr -d '\r' | grep -Eq '[0-9]+' ||
        adb_cmd shell ps -A 2>/dev/null | grep -Fq 'dz.oran.ilham'
}
home_visible() {
    { grep -Fq 'مواقيت الصلاة' "$evidence/ui.xml" || grep -Fq 'Prayer times' "$evidence/ui.xml"; } &&
    { grep -Fq 'الصلاة القادمة' "$evidence/ui.xml" || grep -Fq 'Next prayer' "$evidence/ui.xml"; }
}
collect() {
    adb_cmd logcat -d -v threadtime > "$evidence/logcat.txt" 2>&1 || true
    adb_cmd shell dumpsys activity activities > "$evidence/activities.txt" 2>&1 || true
    adb_cmd exec-out screencap -p > "$evidence/screenshot.png" 2>/dev/null || true
    if adb_cmd shell 'test -f /sdcard/Android/data/dz.oran.ilham/files/last-crash.txt' 2>/dev/null; then
        adb_cmd shell cat /sdcard/Android/data/dz.oran.ilham/files/last-crash.txt > "$evidence/last-crash-external.txt" 2>/dev/null || true
    fi
    if adb_cmd shell run-as dz.oran.ilham cat files/last-crash.txt > "$evidence/last-crash-internal.txt" 2>/dev/null; then
        if [[ ! -s "$evidence/last-crash-internal.txt" ]]; then rm -f "$evidence/last-crash-internal.txt"; fi
    else
        rm -f "$evidence/last-crash-internal.txt"
    fi
    if [[ -f "$evidence/screenshot.png" && ! -s "$evidence/screenshot.png" ]]; then rm -f "$evidence/screenshot.png"; fi
}
trap collect EXIT

adb_cmd get-state | tee "$evidence/adb-state.txt"
{
    printf 'model='; adb_cmd shell getprop ro.product.model
    printf 'manufacturer='; adb_cmd shell getprop ro.product.manufacturer
    printf 'sdk='; adb_cmd shell getprop ro.build.version.sdk
    printf 'release='; adb_cmd shell getprop ro.build.version.release
} | tr -d '\r' | tee "$evidence/device.txt"
if [[ -n "$expected_sdk" ]]; then
    actual_sdk=$(adb_cmd shell getprop ro.build.version.sdk | tr -d '\r')
    if [[ "$actual_sdk" != "$expected_sdk" ]]; then
        printf 'Expected SDK %s, got %s\n' "$expected_sdk" "$actual_sdk" >&2
        exit 1
    fi
fi
adb_cmd install -r -t "$apk" | tee "$evidence/install.txt"
adb_cmd shell am force-stop dz.oran.ilham
adb_cmd logcat -c
adb_cmd shell input keyevent 224 || true
adb_cmd shell input keyevent 82 || true
adb_cmd shell am start -W -n dz.oran.ilham/.MainActivity | tee "$evidence/launch.txt"

visible=false
for ((attempt=0; attempt<45; attempt++)); do
    adb_cmd logcat -d -v threadtime > "$evidence/logcat.txt" 2>&1 || true
    if crash_detected; then
        printf 'Application crash detected after launch.\n' >&2
        grep -A 45 -B 5 -E 'FATAL EXCEPTION|IlhamCrash|Process: dz\.oran\.ilham' "$evidence/logcat.txt" >&2 || true
        exit 1
    fi
    if adb_cmd shell uiautomator dump /sdcard/ilham-ui.xml > "$evidence/ui-dump-command.txt" 2>&1; then
        adb_cmd shell cat /sdcard/ilham-ui.xml > "$evidence/ui.xml" 2>/dev/null || true
        if home_visible && process_alive; then visible=true; break; fi
    fi
    sleep 1
done
if [[ "$visible" != true ]]; then
    printf 'Home screen markers did not appear.\n' >&2
    if [[ -f "$evidence/ui.xml" ]]; then head -c 4000 "$evidence/ui.xml" >&2; fi
    exit 1
fi
sleep 10
adb_cmd logcat -d -v threadtime > "$evidence/logcat.txt" 2>&1 || true
if crash_detected || ! process_alive; then
    printf 'Application stopped after the home screen appeared.\n' >&2
    grep -A 45 -B 5 -E 'FATAL EXCEPTION|IlhamCrash|Process: dz\.oran\.ilham' "$evidence/logcat.txt" >&2 || true
    exit 1
fi
adb_cmd shell uiautomator dump /sdcard/ilham-ui.xml > "$evidence/ui-dump-command.txt" 2>&1
adb_cmd shell cat /sdcard/ilham-ui.xml > "$evidence/ui.xml"
if ! home_visible; then
    printf 'Home screen no longer visible.\n' >&2
    exit 1
fi
printf 'PASS: installed APK; home screen rendered and stayed alive for 10 seconds; no crash in logcat.\n' | tee "$evidence/result.txt"
