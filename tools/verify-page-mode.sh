#!/usr/bin/env bash
set -euo pipefail

serial=${1:?ADB serial required}
evidence=${2:?Evidence directory required}
mkdir -p "$evidence"
last_checkpoint='initializing'

adb_cmd() { adb -s "$serial" "$@"; }
annotate() {
    local title=$1 text=$2
    text=${text//'%'/'%25'}
    text=${text//$'\r'/'%0D'}
    text=${text//$'\n'/'%0A'}
    printf '::error::%s: %s\n' "$title" "$text"
}
checkpoint() {
    last_checkpoint=$1
    printf '%s\n' "$last_checkpoint" | tee -a "$evidence/page-progress.txt"
    printf '::notice::%s\n' "$last_checkpoint"
}
process_alive() {
    adb_cmd shell pidof dz.oran.ilham 2>/dev/null | tr -d '\r' | grep -Eq '[0-9]+' ||
        adb_cmd shell ps -A 2>/dev/null | grep -Fq 'dz.oran.ilham'
}
crash_detected() {
    grep -Eq 'FATAL EXCEPTION|IlhamCrash|Process: dz\.oran\.ilham' "$evidence/page-logcat.txt" ||
        grep -Eq 'FATAL EXCEPTION|IlhamCrash|Process: dz\.oran\.ilham' "$evidence/logcat.txt"
}
assert_alive() {
    if ! process_alive; then printf 'Qur’an Page Mode process is not alive.\n' >&2; exit 1; fi
}
collect() {
    local status=$?
    adb_cmd logcat -d -v threadtime > "$evidence/page-logcat.txt" 2>&1 || true
    adb_cmd shell dumpsys activity activities > "$evidence/page-activities.txt" 2>&1 || true
    adb_cmd exec-out screencap -p > "$evidence/page-failure.png" 2>/dev/null || true
    if (( status != 0 )); then
        printf 'FAIL: Qur’an Page Mode verification (exit %s) after %s.\n' "$status" "$last_checkpoint" > "$evidence/page-result.txt"
        annotate 'Page Mode failure' "$last_checkpoint"
        if [[ -s "$evidence/page-ui-current.xml" ]]; then
            local summary
            summary=$(grep -oE '(text|content-desc)="[^"]+"' "$evidence/page-ui-current.xml" | head -n 45 || true)
            printf '%s\n' "$summary" >&2
            annotate 'Page Mode accessibility text' "$summary"
        fi
        if [[ -s "$evidence/page-logcat.txt" ]]; then
            grep -A 45 -B 3 -E 'FATAL EXCEPTION|IlhamCrash|Process: dz\.oran\.ilham|AndroidRuntime' "$evidence/page-logcat.txt" | head -n 65 >&2 || true
        fi
    fi
}
trap collect EXIT

size=$(adb_cmd shell wm size | tr -d '\r' | grep -oE '[0-9]+x[0-9]+' | head -n1)
first=${size%x*}; second=${size#*x}
if (( first < second )); then screen_width=$first; screen_height=$second; else screen_width=$second; screen_height=$first; fi
if (( screen_width % 2 != 0 )); then printf 'Cannot derive an exact 320dp width from %s.\n' "$size" >&2; exit 1; fi
density=$((screen_width / 2))
adb_cmd shell wm density "$density"
adb_cmd shell settings put system font_scale 1.3
adb_cmd shell am force-stop dz.oran.ilham
adb_cmd shell am start -W -n dz.oran.ilham/.MainActivity > "$evidence/page-launch.txt"
{
    printf 'physical-size=%s\n' "$size"
    printf 'density=%s\n' "$density"
    printf 'width-dp=%s\n' "$((screen_width * 160 / density))"
    printf 'font-scale='; adb_cmd shell settings get system font_scale
    adb_cmd shell wm density
} | tr -d '\r' | tee "$evidence/page-display.txt"
if [[ $(adb_cmd shell settings get system font_scale | tr -d '\r') != '1.3' ]]; then printf 'Font scale did not become 1.3.\n' >&2; exit 1; fi
if (( screen_width * 160 / density != 320 )); then printf 'Display width is not 320dp.\n' >&2; exit 1; fi

dump() {
    if ! adb_cmd shell uiautomator dump /sdcard/ilham-page-ui.xml > "$evidence/page-ui-dump-command.txt" 2>&1; then return 1; fi
    adb_cmd shell cat /sdcard/ilham-page-ui.xml > "$evidence/page-ui-current.xml" 2>/dev/null
}
ui_match() {
    local mode=$1 pattern=$2
    python3 - "$evidence/page-ui-current.xml" "$mode" "$pattern" "$screen_width" "$screen_height" <<'PY'
import re
import sys
import unicodedata
import xml.etree.ElementTree as ET

path, mode, pattern, width, height = sys.argv[1:]
width, height = int(width), int(height)
try:
    root = ET.parse(path).getroot()
except (OSError, ET.ParseError):
    sys.exit(1)

letters = str.maketrans({'أ':'ا','إ':'ا','آ':'ا','ٱ':'ا','ٰ':'ا','ى':'ي','ے':'ي','ؤ':'و','ئ':'ي','’':"'",'‘':"'",'ـ':''})
def normalize(value):
    value = unicodedata.normalize('NFKC', value).translate(letters)
    value = ''.join(char for char in value if unicodedata.category(char) not in ('Mn', 'Cf'))
    value = ''.join(str(ord(char)-ord('٠')) if '٠' <= char <= '٩' else str(ord(char)-ord('۰')) if '۰' <= char <= '۹' else char for char in value)
    return ' '.join(value.split())

def bounds(node):
    match = re.fullmatch(r'\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]', node.get('bounds', ''))
    return tuple(map(int, match.groups())) if match else (0, 0, 0, 0)

def visible(rect):
    x1,y1,x2,y2 = rect
    return x2 > x1 and y2 > y1 and x2 > 0 and y2 > 0 and x1 < width and y1 < height

def inside(rect):
    x1,y1,x2,y2 = rect
    return 0 <= x1 < x2 <= width and 0 <= y1 < y2 <= height

def values(node):
    return [normalize(node.get(key, '')) for key in ('text', 'content-desc') if node.get(key)]

def walk(node, parents=()):
    yield node, parents
    for child in node:
        yield from walk(child, parents + (node,))

nodes = list(walk(root))
def matching(expression):
    regex = re.compile(normalize(expression), re.I)
    return [(node, parents) for node, parents in nodes if visible(bounds(node)) and any(regex.search(value) for value in values(node))]

def coordinate(node, parents):
    for candidate in (node, *reversed(parents)):
        if candidate.get('clickable') == 'true' and candidate.get('enabled') != 'false' and inside(bounds(candidate)):
            x1,y1,x2,y2 = bounds(candidate)
            return (x1+x2)//2, (y1+y2)//2
    x1,y1,x2,y2 = bounds(node)
    return max(1, min(width-1, (x1+x2)//2)), max(1, min(height-1, (y1+y2)//2))

if mode == 'has':
    sys.exit(0 if matching(pattern) else 1)
if mode == 'node':
    found = [(node, parents) for node, parents in matching(pattern) if inside(bounds(node))]
    if not found: sys.exit(1)
    print(*coordinate(*found[0]))
    sys.exit(0)
if mode == 'field':
    for node, parents in nodes:
        if 'EditText' in node.get('class', '') and visible(bounds(node)):
            print(*coordinate(node, parents)); sys.exit(0)
    sys.exit(1)
if mode == 'nav':
    direction, target = pattern.split(':')
    fraction = {'quran': 0.7 if direction == 'rtl' else 0.3, 'settings': 0.1 if direction == 'rtl' else 0.9}[target]
    candidates = []
    for node, parents in nodes:
        rect = bounds(node)
        if node.get('clickable') == 'true' and inside(rect) and rect[1] > height * 0.75 and rect[2]-rect[0] >= width * 0.08 and rect[3]-rect[1] >= height * 0.025:
            candidates.append((abs((rect[0]+rect[2])/2-width*fraction), node, parents))
    if candidates:
        _, node, parents = min(candidates, key=lambda item: item[0])
        print(*coordinate(node, parents)); sys.exit(0)
    sys.exit(1)
if mode == 'layout':
    if pattern == 'rtl':
        patterns = {'scroll':'^وضع التمرير$','page-mode':'^وضع الصفحات$','previous':'^السابق$','page':'الصفحة [0-9]+\s*/\s*604','next':'^التالي$','jump-page':'^انتقل إلى صفحة$','jump-surah':'^انتقل إلى سورة$'}
    else:
        patterns = {'scroll':'^Scroll mode$','page-mode':'^Page mode$','previous':'^Previous$','page':'Page [0-9]+\s*/\s*604','next':'^Next$','jump-page':'^Jump to page$','jump-surah':'^Jump to surah$'}
    rects = {}
    for name, expression in patterns.items():
        found = matching(expression)
        if not found: print(f'Missing {name}', file=sys.stderr); sys.exit(1)
        node = found[0][0]
        rect = bounds(node)
        if not (0 <= rect[0] < rect[2] <= width and 0 <= rect[1] < rect[3] <= height):
            print(f'Clipped {name}: {rect}', file=sys.stderr); sys.exit(1)
        rects[name] = rect
    for i, (name, rect) in enumerate(rects.items()):
        for other, candidate in list(rects.items())[i+1:]:
            overlap = max(0, min(rect[2], candidate[2])-max(rect[0], candidate[0])) * max(0, min(rect[3], candidate[3])-max(rect[1], candidate[1]))
            if overlap > 2: print(f'Overlap {name}/{other}: {rect} {candidate}', file=sys.stderr); sys.exit(1)
    def center(name): return (rects[name][0]+rects[name][2])/2
    if pattern == 'rtl' and not (center('scroll') > center('page-mode') and center('previous') > center('next')): sys.exit(1)
    if pattern == 'ltr' and not (center('scroll') < center('page-mode') and center('previous') < center('next')): sys.exit(1)
    print('PASS: 320dp / 130% controls visible, non-overlapping and '+pattern.upper())
    sys.exit(0)
sys.exit(1)
PY
}

wait_text() {
    local pattern=$1 attempts=${2:-30}
    for ((i=0; i<attempts; i++)); do
        if dump && ui_match has "$pattern"; then return 0; fi
        sleep 1
    done
    printf 'Missing UI text: %s\n' "$pattern" >&2
    return 1
}
wait_page() {
    local page=$1 attempts=${2:-30}
    wait_text "(Page|الصفحة)\\s*$page\\s*/\\s*604" "$attempts"
    assert_alive
}
tap_pattern() {
    local pattern=$1 attempts=${2:-20} point
    for ((i=0; i<attempts; i++)); do
        if dump && point=$(ui_match node "$pattern"); then
            read -r x y <<< "$point"
            adb_cmd shell input tap "$x" "$y"
            sleep 0.4
            return 0
        fi
        sleep 1
    done
    printf 'Could not tap UI text: %s\n' "$pattern" >&2
    return 1
}
tap_nav() {
    local target=$1 direction=$2 point pattern
    if [[ "$target" == quran ]]; then pattern="^(Qur’an|Qur'an|القرآن)$"; else pattern='^(Settings|الإعدادات)$'; fi
    for ((i=0; i<15; i++)); do
        if dump && point=$(ui_match node "$pattern"); then break; fi
        if dump && point=$(ui_match nav "$direction:$target"); then break; fi
        sleep 1
    done
    if [[ -z "${point:-}" ]]; then
        if [[ "$target" == quran ]]; then
            if [[ "$direction" == rtl ]]; then x=$((screen_width*7/10)); else x=$((screen_width*3/10)); fi
        else
            if [[ "$direction" == rtl ]]; then x=$((screen_width/10)); else x=$((screen_width*9/10)); fi
        fi
        y=$((screen_height-density*60/160))
    else
        read -r x y <<< "$point"
    fi
    adb_cmd shell input tap "$x" "$y"
    sleep 0.5
}
scroll_down() {
    adb_cmd shell input swipe "$((screen_width/2))" "$((screen_height*75/100))" "$((screen_width/2))" "$((screen_height*35/100))" 350
    sleep 0.6
}
ensure_text() {
    local pattern=$1
    for ((i=0; i<10; i++)); do
        if dump && ui_match has "$pattern"; then return 0; fi
        scroll_down
    done
    printf 'Missing UI text after scrolling: %s\n' "$pattern" >&2
    return 1
}
ensure_tap() {
    local pattern=$1
    for ((i=0; i<5; i++)); do
        if dump && ui_match node "$pattern" >/dev/null; then tap_pattern "$pattern"; return 0; fi
        scroll_down
    done
    printf 'Could not find tappable UI text: %s\n' "$pattern" >&2
    return 1
}
assert_layout() {
    dump
    ui_match layout "$1" | tee -a "$evidence/page-layout.txt"
}
capture() {
    local name=$1
    dump || true
    if [[ -s "$evidence/page-ui-current.xml" ]]; then cp "$evidence/page-ui-current.xml" "$evidence/page-$name.xml"; fi
    adb_cmd exec-out screencap -p > "$evidence/page-$name.png" 2>/dev/null || true
    if [[ -f "$evidence/page-$name.png" && ! -s "$evidence/page-$name.png" ]]; then rm -f "$evidence/page-$name.png"; fi
}
swipe_page() {
    local direction=$1
    if [[ "$direction" == rtl ]]; then
        adb_cmd shell input swipe "$((screen_width/5))" "$((screen_height*62/100))" "$((screen_width*4/5))" "$((screen_height*62/100))" 400
    else
        adb_cmd shell input swipe "$((screen_width*4/5))" "$((screen_height*62/100))" "$((screen_width/5))" "$((screen_height*62/100))" 400
    fi
    sleep 0.8
}
jump_page() {
    local value=$1 point
    tap_pattern '^(Jump to page|انتقل إلى صفحة)$'
    for ((i=0; i<20; i++)); do
        if dump && point=$(ui_match field ''); then break; fi
        sleep 1
    done
    if [[ -z "${point:-}" ]]; then printf 'Page number field did not appear.\n' >&2; return 1; fi
    read -r x y <<< "$point"
    adb_cmd shell input tap "$x" "$y"
    adb_cmd shell input keyevent 123
    for ((i=0; i<8; i++)); do adb_cmd shell input keyevent 67; done
    adb_cmd shell input text "$value"
    adb_cmd shell input keyevent 66
    if ! wait_page "$value" 4 2>/dev/null; then tap_pattern '^(Go|انتقال)$'; wait_page "$value"; fi
}
restart_quran() {
    adb_cmd shell am force-stop dz.oran.ilham
    adb_cmd shell am start -W -n dz.oran.ilham/.MainActivity > "$evidence/page-relaunch.txt"
    wait_text '^(Prayer times|مواقيت الصلاة)$'
    tap_nav quran rtl
}
check_special() {
    local start=$1 end=$2 ayah=$3 snippet=$4
    jump_page "$start"
    ensure_text "(Ayah $ayah|الآية $ayah).* (Continues on page $end|تستمر في الصفحة $end)"
    ensure_text "$snippet"
    capture "warsh-$start-$ayah"
    assert_alive
    tap_pattern '^(Next|التالي)$'
    wait_page "$end"
    ensure_text "(Ayah $ayah|الآية $ayah).* (Continues from page $start|تستمر من الصفحة $start)"
    ensure_text "$snippet"
    capture "warsh-$end-$ayah"
    assert_alive
}

checkpoint 'Configured 320dp / 130% and relaunched the exact APK'
wait_text '^(Prayer times|مواقيت الصلاة)$'
tap_nav quran rtl
checkpoint 'Tapped Qur’an navigation; waiting for the Page Mode button'
tap_pattern '^(Page mode|وضع الصفحات)$'
checkpoint 'Tapped Page Mode; waiting for Hafs page 1'
wait_page 1
checkpoint 'Hafs page 1 rendered; checking RTL layout'
assert_layout rtl
capture hafs-1

tap_pattern '^(Next|التالي)$'
wait_page 2
capture hafs-2
swipe_page rtl
wait_page 3
capture hafs-3
jump_page 604
capture hafs-604

tap_pattern '^(Jump to surah|انتقل إلى سورة)$'
ensure_tap '2\. (البقرة|Al-Baqarah)'
wait_page 2
capture hafs-surah-2
restart_quran
wait_page 2
capture hafs-restored
checkpoint 'Hafs next, swipe, page/surah jumps and restart restore passed'

tap_nav settings rtl
ensure_tap '^(Warsh|ورش)$'
wait_text '^(Warsh|ورش)$'
tap_nav quran rtl
wait_page 1
checkpoint 'Warsh page 1 header rendered; checking Warsh verse text'
wait_text 'الحمد لله رب العالمين'
checkpoint 'Warsh page 1 rendered; Hafs-to-Warsh switch passed'
capture warsh-1

tap_pattern '^(Next|التالي)$'
wait_page 2
capture warsh-2
swipe_page rtl
wait_page 3
capture warsh-3

check_special 85 86 44 'الم تر'
check_special 317 318 86 'اخلفنا'
check_special 354 355 36 'بيوت'
# The fourth verse starts on page 355, which also contains the previous verse's continuation.
ensure_text '(Ayah 42|الآية 42).* (Continues on page 356|تستمر في الصفحة 356)'
ensure_text 'سحابا'
capture warsh-355-42
assert_alive
tap_pattern '^(Next|التالي)$'
wait_page 356
ensure_text '(Ayah 42|الآية 42).* (Continues from page 355|تستمر من الصفحة 355)'
ensure_text 'سحابا'
capture warsh-356-42
assert_alive
restart_quran
wait_page 356
capture warsh-restored
checkpoint 'Warsh next, swipe, four special ranges and restart restore passed'

tap_nav settings rtl
ensure_tap '^(English|الإنجليزية)$'
wait_text '^Settings$'
tap_nav quran ltr
wait_page 356
assert_layout ltr
capture warsh-en-356
swipe_page ltr
wait_page 357
capture warsh-en-357

tap_pattern '^(Scroll mode|وضع التمرير)$'
wait_text '^(Ayah [0-9]+|الآية [0-9]+)$'
if dump && ui_match has '^Page 357 / 604$'; then printf 'Page header remained in scrolling mode.\n' >&2; exit 1; fi
capture scroll-mode
tap_pattern '^(Page mode|وضع الصفحات)$'
wait_page 357
capture warsh-final
checkpoint 'English LTR swipe and scrolling/Page Mode switch passed; checking final liveness'

sleep 10
assert_alive
adb_cmd logcat -d -v threadtime > "$evidence/page-logcat.txt" 2>&1 || true
if crash_detected; then printf 'Application crash detected during Qur’an Page Mode verification.\n' >&2; exit 1; fi
summary='PASS: Hafs then Warsh Page Mode; next and RTL/LTR swipe; page/surah jumps; four Warsh ranges; per-riwayah restore; scrolling switch; 320dp/130% layout; process alive 10s; no crash.'
printf '%s\n' "$summary" | tee "$evidence/page-result.txt"
printf '::notice::%s\n' "$summary"
