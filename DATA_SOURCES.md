# Ilham — Data Sources & Assets

> **For the programmer:** everything below is already downloaded, cleaned and
> placed in the repo under `app/src/main/assets/`. **Do not download anything,
> do not replace or delete these files.** Your job is to write the code around them.

All paths below are relative to `app/src/main/assets/`.

## 1. Qur'an text (offline, embedded)

Source: [thetruetruth/quran-data-kfgqpc](https://github.com/thetruetruth/quran-data-kfgqpc)
— data of the King Fahd Glorious Qur'an Printing Complex (KFGQPC).
Prepared locally: minified JSON, converted to UTF-8 without BOM.

| File | Content |
|---|---|
| `quran/hafs_smart.json` | Hafs 'an 'Asim, 6236 ayahs, 114 surahs, 30 ajza' |
| `quran/warsh.json` | Warsh 'an Nafi', **6214 ayahs** (Warsh counting differs from Hafs — this is correct, not a bug) |
| `fonts/hafssmart.ttf` | KFGQPC Hafs Smart font — **mandatory** to render Hafs |
| `fonts/warsh.ttf` | KFGQPC Warsh font |

### ⚠️ Critical rendering notes

- **Hafs (`hafs_smart.json`)**: the `aya_text` field does **not** contain normal
  Arabic letters — it contains Private-Use-Area glyph codes that only render
  correctly with `fonts/hafssmart.ttf`. Render it with that font family.
  The readable plain field is `aya_text_emlaey` (Imla'i script, no font needed)
  — use it for **search** and as a plain-text fallback.
- **Warsh (`warsh.json`)**: `aya_text` is normal Unicode Arabic — render with
  Amiri (or `fonts/warsh.ttf`). There is no `aya_text_emlaey` field; derive the
  search text from `aya_text` by stripping diacritics (see task spec).

Fields (both files): `id` (global ayah number), `jozz` (1–30), `sura_no` (1–114),
`sura_name_ar`, `sura_name_en`, `page`, `line_start`, `line_end`, `aya_no`
(ayah number inside the surah), `aya_text`. Hafs additionally has
`aya_text_emlaey`.

## 2. Hadith (offline, embedded) — Sahih only

Source: [CheeseWithSauce/HadithsJSONFormat](https://github.com/CheeseWithSauce/HadithsJSONFormat)
(MIT), data originating from sunnah.com. Prepared locally: BOM removed,
the `english` and `collection` fields were stripped (Arabic-only app content),
files kept per-book so the app can load a book lazily.

| Path | Content |
|---|---|
| `hadith/bukhari/*.json` | Sahih al-Bukhari — 97 book files, 7277 hadiths |
| `hadith/muslim/*.json` | Sahih Muslim — 57 book files, 7459 hadiths |
| `hadith/index.json` | Index of all 154 books: `{collection, file, title, count}` — start here |

Record fields: `id`, `book` (e.g. `"1 Revelation كتاب بدء الوحى"`),
`arabic`, `reference` (full sunnah.com reference string), `grade`
(e.g. `"Sahih al-Bukhari 1"`).

Decision: **only Bukhari + Muslim** are included, to honour the spec
"قسم الأحاديث الصحيحة فقط". Other collections from the same source repo
(Abu Dawud, Tirmidhi, …) were deliberately not copied — they mix sahih/hasan/da'if.

## 3. Adhkar (offline, embedded)

Source: [Seen-Arabic/Morning-And-Evening-Adhkar-DB](https://github.com/Seen-Arabic/Morning-And-Evening-Adhkar-DB)
(MIT). Prepared locally: slimmed to the fields the app needs (empty `audio`,
`hadith_text`, `explanation_of_hadith_vocabulary` dropped).

| File | Content |
|---|---|
| `azkar/ar.json` | 34 adhkar in Arabic |
| `azkar/en.json` | same 34 in English (+ `translation`, `transliteration`) |

Fields: `order`, `content`, `count` (repetitions), `count_description`,
`fadl` (virtue/source note), `source`, `type` where
**`type` 0 = morning & evening, 1 = morning only, 2 = evening only**.

## 4. Fonts for UI / religious text

| File | Source | License |
|---|---|---|
| `fonts/Amiri-Regular.ttf` | [Youssif-Salama/amiri-font](https://github.com/Youssif-Salama/amiri-font) | SIL OFL 1.1 |
| `fonts/Amiri-Bold.ttf` | same mirror of the Amiri project | SIL OFL 1.1 |

Use Amiri for hadith/azkar/duas text and Warsh Qur'an text. UI chrome may use
the system sans together with Amiri for titles/religious text.

## 5. Adhan audio (offline, embedded)

`audio/adhan.mp3` — Adhan by Mishary Rashid Alafasy (1.9 MB), taken from
[abodehq/Athan-MP3](https://github.com/abodehq/Athan-MP3) (that repo specifies
no license — fine for this free, no-ads APK used as-is; **verify/replace before
any Play Store publication**). The same repo contains 13 other adhan voices if
a "choose adhan voice" setting is added later.

## 6. Prayer times + Qibla library (dependency, not assets)

Do **not** vendor this code. Add the Maven Central dependency:

```kotlin
implementation("com.batoulapps.adhan:adhan2:0.0.7")
```

Source: [batoulapps/adhan-kotlin](https://github.com/batoulapps/adhan-kotlin) (MIT) —
the Kotlin port of the well-known Adhan library. It provides `PrayerTimes`
(calculation methods + madhab), `SunnahTimes`, and `Qibla` direction from
coordinates — everything needed for prayer times and the Qibla compass.
Pure calculation, zero network, works fully offline. Requires minSdk ≥ 26
(we target 30, so no desugaring needed).
Inspect the library's own API (class/enum names) from the dependency itself —
do not guess method names.

Suggested defaults (user-selectable in Settings):
calculation method **Muslim World League**, madhab **Standard**
(the Shafi'i/Maliki/Hanbali Asr rule — Algeria follows the Maliki school).

## 7. Qur'an recitation audio — NOT embedded; explicit downloads (owner decision, Dec 2026)

Embedding recitation would exceed the app-size budget (hard cap **250 MB for the
installed APK/AAB**; current assets are ~29 MB total, so the APK itself should end
far below the cap). The adopted model is **explicit download — never silent
stream-to-cache**:

- **Per-surah download:** a "download this surah's recitation" button fetches the
  complete surah audio file; playback is enabled only after the file is complete
  and verified (size/checksum). Playing a partial file is forbidden — this solves
  the "user stopped halfway, is the rest saved?" problem structurally.
- **Download all:** all 114 surahs queue sequentially with per-surah + overall
  progress, pause/resume/cancel, and a clear storage-size warning + confirmation
  before starting (a full-Qur'an recitation is on the order of gigabytes depending
  on reciter/bitrate — compute the exact estimate from the chosen source in Phase 2).
- Per-surah state is persisted: not downloaded / downloading (%) / paused-partial /
  complete-and-playable-offline / corrupted (re-download). Partial files resume via
  HTTP Range when the server supports it, otherwise restart — but never play.
- Files live in app-managed storage, listed in-app with used space and per-surah /
  download-all deletion. The 250 MB cap applies to the APK only, never to these
  user downloads (show their size separately in Settings/UI).

Phase 2 (not Phase 1): centralise one `AudioConfig` with the AlQuran Cloud CDN
pattern — per-surah:
`https://cdn.islamic.network/quran/audio-surah/{bitrate}/ar.alafasy/{surahNumber}.mp3`
— and **verify this pattern, available bitrates and file sizes against the
provider's current docs when implementing**, since it lives in exactly one constant.
Playback of completed files via Media3/ExoPlayer from local files only. Note: Warsh
audio is scarcer than Hafs; the per-surah CDN above is Hafs — Warsh recitation
downloads need their own verified source in Phase 2 if offered.

## 8. Home quick-search index + challenge rules (added Dec 2026)

| Path | Content |
|---|---|
| `search/home_index_ar.json` | Titles/sections index for the **home-screen quick search only** (13 destinations with Arabic/English titles + keywords). Contains **no** Qur'an or hadith text. The `id` is the stable destination key the programmer maps to routes. |
| `challenges/rules_ar.json` | Challenge-bot rule set (22 context rules, deterministic engine — **not** a generative model). Every hadith reference was validated to exist, with matching grade, in the embedded Bukhari/Muslim files. Full spec: `docs/CHALLENGE_BOT_SPEC.md`. |

Search architecture (binding): three separate **local** searches — home (titles above),
Mushaf (ayah text), Hadith (book title + Arabic text + reference). Voice input is an
optional input method (Android SpeechRecognizer, Arabic) feeding the same text
fields; it may depend on the device recognition service/network, must fail gracefully,
and the app never stores audio. See `docs/PROGRAMMER_ADDENDUM_02.md`.

## 9. Assets summary (verified 2025-12-25; extended Dec 2026)

```
app/src/main/assets/
├── quran/   hafs_smart.json (6236) · warsh.json (6214)
├── hadith/  index.json (154 books) · bukhari/ (7277) · muslim/ (7459)
├── azkar/   ar.json (34) · en.json (34)
├── fonts/   hafssmart.ttf · warsh.ttf · Amiri-Regular.ttf · Amiri-Bold.ttf
└── audio/   adhan.mp3 (Mishary Alafasy)
```
Total ≈ 29 MB · every JSON validated parseable · every Qur'an surah count = 114.
