# TASK 5 — Phase 2 Kickoff (message to the programmer)

> Corrected English version, 2026-12-27. It replaces an Arabic draft written earlier the same day in violation of the standing decision that programmer-facing task messages are written in English (see `docs/DECISIONS_AND_CHANGES_LOG.md`, correction entry 2026-12-27).

---

From: Project management (consultant) — To: The programmer — Start of Phase 2
Branch: `arena/36bb73f5-android` | Starting point: `fb8a472` | Date: 2026-12-27

Phase 1 is closed in development and proof: the build and the Android 17 emulator launch verification are both green on the same SHA (Build run 52032264737, Verify run 52032264725), and both startup-crash fixes (tabular Hijri calendar + providing `LocalActivityResultRegistryOwner`) are evidenced. Phase 2 now starts with the task defined below.

## 1) Everything you need — links and files (your single source of truth; do not invent links)

1. Repository: https://github.com/abderrahimzuro-debug/Android
2. Your branch and starting point: `arena/36bb73f5-android` at `fb8a472`
   (work on this same branch; no new branch, no `main`)
3. Current development status (where we are across phases):
   https://github.com/abderrahimzuro-debug/Android/blob/main/DEVELOPMENT_STATUS.md
4. Binding decisions & changes log:
   https://github.com/abderrahimzuro-debug/Android/blob/main/docs/DECISIONS_AND_CHANGES_LOG.md
5. Data sources and licenses (at your branch root):
   https://github.com/abderrahimzuro-debug/Android/blob/arena/36bb73f5-android/DATA_SOURCES.md
6. Previous task briefs (context):
   - TASK 1: https://github.com/abderrahimzuro-debug/Android/blob/main/docs/PROGRAMMER_TASK_01.md
   - Addendum 02: https://github.com/abderrahimzuro-debug/Android/blob/main/docs/PROGRAMMER_ADDENDUM_02.md
   - Challenge bot spec: https://github.com/abderrahimzuro-debug/Android/blob/main/docs/CHALLENGE_BOT_SPEC.md
7. Reference code on your branch (read before you touch anything):
   - MainActivity (current providers + debug-only crash capture):
     `app/src/main/java/dz/oran/ilham/MainActivity.kt`
   - Tabular calendar: `app/src/main/java/dz/oran/ilham/feature/home/TabularIslamicCalendar.kt`
   - Search field & launchers: `app/src/main/java/dz/oran/ilham/core/ui/Components.kt` (SearchField) and `app/src/main/java/dz/oran/ilham/feature/settings/SettingsScreen.kt`
   - CI gates: `.github/workflows/build-android.yml`, `.github/workflows/verify-launch.yml`, `tools/verify-launch.sh`, `tools/TabularCalendarChecks.kt`
8. Assets (read-only — zero changes):
   `app/src/main/assets/` — including `search/home_index_ar.json`, `challenges/rules_ar.json`, Qur'an/Hadith/Adhkar data, fonts, and the adhan audio.
9. Phase 1 closure evidence (runs):
   - Build: https://github.com/abderrahimzuro-debug/Android/actions/runs/52032264737
   - Verify: https://github.com/abderrahimzuro-debug/Android/actions/runs/52032264725

## 2) Frozen stack and standing constraints (violating any = immediate rejection)

- Gradle 8.9, AGP 8.7.3, Kotlin/Compose 2.0.21, BOM 2024.12.01, Java 17
- compileSdk 35, targetSdk 35, minSdk 29 — no changes to any of them
- No new dependencies in this task, at all
- Zero diff in `assets/` versus the reference commit `0b64d47` (CI enforces it)
- The four special Warsh records (ids 536, 2434, 2824, 2830) are handled in code only; never edit `warsh.json` or any asset
- Preserve: the tabular calendar, the Owner provider in MainActivity, all API 31+/33+ guards, and both CI gates as they are (see prohibition on weakening checks below)
- No Qur'an recitation audio in this task (no download, no playback, no streaming)
- Resulting APK stays below 250 MB

## 3) Mandatory documentation rules (new, condition for accepting any work)

Management observed scope drift and information leakage during Phase 1, so from now on:
1. Create `docs/PROGRAMMER_LOG.md` on your branch and update it with every batch of work: what changed, why, and the related run links.
2. Clear commit messages starting with `[TASK5]` followed by a short, accurate description.
3. No silent changes and no task switching: work on TASK 5 exactly as briefed. If any information is missing or you believe a deviation is necessary: STOP, write the question or proposed deviation in `PROGRAMMER_LOG.md`, and wait for management's reply. Improvising scope is rejected and will be reworked.
4. Any new link or source you propose must be documented in your log with its license before any use, and must not enter the code before management approves it.
5. At task closure, write a closing summary in the log: commits + runs + APK size + what was actually tested (emulator/device/manual) and what was not. Never write "passed" without verifiable evidence.

## 4) TASK 5 scope (Phase 2, first task)

Why this first: Qur'an recitation audio (the nominal first Phase 2 item) has a standing precondition agreed from the start — an approved, documented mp3 source — which does not exist yet. Phase 2 therefore starts with Page Mode, which relies solely on the already-documented bundled data. Audio groundwork is a strictly limited written step below; audio itself will be a separate later task after source approval.

### A) Qur'an Page Mode in the reader — required
1. Page-by-page Qur'an display (604 pages) driven by the page fields already present in the bundled Hafs and Warsh data, for both narrations.
2. Navigation: previous/next + swipe, jump to page or surah, and persistence of the last reading position with restore on reopen.
3. The four special Warsh records must render safely in place (text page value, reversed lines) — no crash, no asset edits.
4. The current scrolling reading mode stays intact and unbroken; Page Mode is an added option inside the Qur'an reader, switchable between the two modes.
5. RTL/LTR following the app language, dp/sp only, correct at 320dp and at 130% system font with no clipping or overlap, fully offline.
6. No new assets, no new dependencies, no version changes.

### B) Audio groundwork — written only, strictly limited
7. In `PROGRAMMER_LOG.md` only (no audio code): propose at most ONE ayah-audio source, documented with its official links, written license, proposed verification method (size/hash), and a plan for explicit full download with verification before any playback, per the project rule. No audio will be implemented before management and the user approve that proposal in a later task.

### C) Launch verification extended — without weakening
8. Extend the Verify steps with an added check: open the Qur'an reader in Page Mode on the emulator (Hafs, then Warsh), navigate at least two pages, crash-free — while the existing home-screen check remains exactly as is. Weakening or removing any existing condition is forbidden.

## 5) Explicit prohibitions (non-compliant work will be sent back)

- Any change to `assets/`, build files, versions, or minSdk/target
- Any new dependency, or any audio code (download/playback/streaming) in this task
- Weakening or removing any part of the existing CI gates
- Removing or disabling any Phase 1 feature (search/mic, prayer, qibla, etc.)
- Modifying the tabular calendar, the Owner provider, or existing API guards
- Any change outside the TASK 5 scope above without prior written documentation and approval

## 6) Acceptance gate (all mandatory, same SHA)

1. Build Android green (including the zero-assets check and the printed APK size < 250 MB).
2. Verify Android launch green: home screen + Page Mode (Hafs and Warsh), no crash in logcat, still alive after navigation.
3. `app-debug.apk` artifact uploaded from exactly that SHA.
4. Complete closing summary in `PROGRAMMER_LOG.md` with the links and numbers above.
5. If any condition cannot be met: STOP, record the cause and evidence in the log, and ask for direction — do not improvise an alternative.

Start now: read everything in section 1 and record your first `PROGRAMMER_LOG.md` entry — "I read X, I understood Y, I ask about Z" — before your first code commit.
Good luck — Project management (consultant), 2026-12-27
