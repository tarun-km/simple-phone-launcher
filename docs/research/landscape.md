# EasyHome Launcher: landscape, gap analysis and design metrics

Checked 21-22 December 2026. Every licence, version and date below is what the named page showed on those days.
"Not verified" means we could not confirm it from a primary page. "NV" in tables means the same.

**How this was done**
- Repos: GitHub API (licence, latest release, last commit on the default branch), README, LICENSE, `strings.xml`, build files.
- F-Droid: the package page and `f-droid.org/api/v1/packages/<id>`. IzzyOnDroid: its API.
- Screenshots: the projects' own fastlane or README screenshots, looked at by eye.
- Models and design guidance: model cards, LICENSE files, w3.org, Android and Apple docs, NHS, Alzheimer's Society, DSDC,
  Inclusion Europe, paper abstracts. Two helper research passes collected sections 4 and 5. We re-checked a sample ourselves
  (sherpa-onnx v2.0.0 release notes, the Piper hi_IN pratham and kn_IN google model cards).
- The head-to-head in section 7 is an **expert heuristic review, not a user study**. No person with dementia or intellectual
  disability tested anything here.

## 1. Open-source launchers

| Product | Licence | Last release seen | Last commit seen | Min Android | Where | What it is, for us |
|---|---|---|---|---|---|---|
| BaldPhone | Apache-2.0 | 13.0.0, GitHub 2020-10-10 (F-Droid added 2020-10-12) | 2022-10-09; README badge "maintenance: translations mostly / 2022" | 5.0 (minSdk 21, targetSdk 29) | F-Droid; Play (variant without recent calls) | Senior UI: 12 tiles a page, 5 pages, SOS page, pills, big keyboard, video tutorials. F-Droid flags "Tracking" (ACRA crash reports). Hindi strings exist |
| Senior Launcher (tobihille) | GPL-3.0-only | 1.7, F-Droid added 2019-01-08 | 2019-01-12 | 5.0 | F-Droid | Two choices: Call, Images. Contacts with a photo and a number become photo buttons; ambulance button. English, German |
| Easy-phone (HOSDVK) | GPL-3.0-only | 0.1, F-Droid added 2021-08-29 | 2021-11-27 | 4.4 | F-Droid | Calls, contacts, SMS, photos with bigger text; a button back to the normal launcher |
| Fossify Launcher | GPL-3.0-only | 1.10.0, 2026-02-17 (F-Droid 2026-02-18, labelled Beta) | 2026-12-20 | 8.0 (minSdk 26) | F-Droid | General launcher: widgets, hide apps, hide labels, fonts. No carer lock. Strings in hi, bn, kn, ml, or, pa, ta, te |
| Simple Launcher (Simple Mobile Tools) | GPL-3.0 | 5.1.1, 2023-09-23 | 2024-06-11 | NV | Not on F-Droid now (API: not found) | Predecessor of Fossify Launcher. Treat as unmaintained |
| Olauncher | GPL-3.0 | GitHub v6.9.17, 2026-09-17; F-Droid v6.10.27 | 2026-11-20 | 7.0 (minSdk 24) | F-Droid, Play, IzzyOnDroid | Text-only list of a few apps, optional date and time. Needs reading. Hindi strings |
| KISS | GPL-3.0+ | v3.30.3, 2026-12-17 (F-Droid 3.30.2) | 2026-12-21 | NV | F-Droid, Play | Search-first: "Type the first letters" of an app or contact. Needs reading and typing |
| Lawnchair | Apache-2.0 (LICENSE.txt; GitHub API says "Other") | v15.0.0-beta3.0, 2026-04-18 (pre-release); nightly 2026-12-21 | 2026-12-21 | 8.0 (minSdk 26) | Play, IzzyOnDroid (15 Beta 3), GitHub; not on main F-Droid | Pixel-style Launcher3 fork. Heavy and feature-rich. Many Indian-language string sets |
| Neo Launcher | GPL-3.0+ (AOSP parts Apache-2.0) | 0.9.3, 2023-12-18 (IzzyOnDroid 0.9.3) | 2026-12-21 | minSdk 26 in current build file (NV for 0.9.3) | IzzyOnDroid | Launcher3/Omega fork for customisation. Not a simple mode |
| Senioren Launcher (cma58) | GPL-3.0 (README badge; GitHub API: NOASSERTION) | v0.8.8, 2026-05-21 | 2026-12-08 | **14+** (README badge) | GitHub | Big tiles (1x1, 2x3, 3x4), PIN-locked settings, SOS with GPS by SMS, SMS remote control from a companion app, fall detection, photo pill reminders, TTS for alarms. Dutch focus |
| SemplicePhone | GPL-3.0 | v0.28.1, 2026-12-13 (repo created 2026-11-01) | 2026-12-20 | **10+** (README badge) | GitHub APK | Big tiles, big time plus weekday and date, hold-to-SOS with countdown and SMS location, long-press reads a tile aloud, says "Calling Maria" first, floating Home button inside other apps, self-hosted family web portal. it, en, de, fr, es |
| Headwind MDM agent | Apache-2.0 | NV | 2026-12-16 | NV | GitHub | MDM agent and kiosk launcher; needs its own server. Reference for a device-owner kiosk |
| Test DPC (Google sample) | Apache-2.0 | NV | 2026-09-21 | NV | GitHub | Sample device policy controller. Reference code for lock task and restrictions |

**Search results worth knowing**
- F-Droid "senior": only Senior Launcher. "elderly": Senior Launcher, Easy-phone, BaldPhone, Homer Audio Player, Aucards,
  Medic Log. "dementia": **no apps**. "kiosk": only web-kiosk browsers (Webview Kiosk, kiFOSSk, FullScreendy).
- GitHub has many tiny senior launchers (0-8 stars), none in an Indian language. Examples: Elderly-Launcher (GPL-3.0, 2021),
  Android-Launcher-for-Senior-Users (MIT, 2021), incoming-call-only-launcher (MIT, 2026), mama-launcher-accessible
  (Apache-2.0, Arabic-first, low-literacy pilot, 2026). None is on F-Droid.
- **Licence trap:** Fossify, Simple Launcher, Olauncher, KISS, Neo, Senior Launcher, SemplicePhone and Senioren Launcher are GPL.
  Copying their code would make EasyHome GPL, not MIT. BaldPhone and Lawnchair are Apache-2.0: code can be reused with the NOTICE kept.

## 2. Closed or paid comparators (short)

| Product | Form | Cost as found | What it does well | Why it does not solve our case |
|---|---|---|---|---|
| BIG Launcher | Android app, since 2011 | Free trial; monthly, yearly or lifetime via Play, price varies by country. Third-party sites say about $10-12 lifetime (NV) | One-tap SOS texts location and calls on speaker after a short cancel countdown; a password locks settings; 70 languages | Paid and closed. Indian languages NV. Our README calls it "English-first": soften that |
| Wiser | Android launcher | Free (third-party articles) | A few big shortcuts: contacts, messages, dialer, camera, gallery | Play listing `com.wiser.home` returned 404 on 2026-12-21, so probably withdrawn (NV) |
| Necta Launcher | Android launcher | Free (third-party review) | Emergency call or SMS by waving a hand over the screen 3 times | Current availability NV |
| Senior Safety Phone (Deskshare) | Android launcher | Free (search snippet) | Big-icon launcher | Play page did not load, so details NV. A different product from Necta |
| Samsung Easy mode | Built into One UI | Free on Samsung | Bigger icons, fonts and spacing (Samsung); high-contrast keyboard and tap-and-hold delay (SamMobile) | Samsung only. No carer lock documented. Still the full phone underneath |
| Pixel Simple View | Pixel 6+, Android 15 QPR1, Dec 2024 | Free on Pixel | Larger text and icons, simpler home, 3-button navigation | Pixel only; not in AOSP (Android Authority). No lock |
| iOS Assistive Access | iPhone and iPad, iOS 17+ | Free with an iPhone | Large image grid or rows; Calls, Camera, Messages (emoji-only keyboard, video selfie), Music, Photos. Exit = triple-click, then the Assistive Access passcode; emergency calls work without it | Needs an iPhone. The benchmark for exit-proofing |
| Doro phones | Dedicated hardware | Phone price NV; Response Premium alarm centre about GBP 15/month (2021 review) | Response button alerts a "Circle of Care" | New hardware, not a hand-me-down phone |
| emporia phones | Dedicated hardware | PURE LTE EUR 99.99 (Finland site); Euphoria LTE EUR 83-96 (retailers) | Emergency button, 5 emergency contacts | New hardware; mostly feature phones |
| GrandPad | Tablet plus service | Tablet about $200-400 plus $40-79 a month (sources disagree) | Family app sends photos and calls; admin portal; blocks unknown callers | US-centred, costly, needs mobile data |

## 3. Day clocks and picture tools

**Dementia day clocks**
- No open-source day clock is on F-Droid. GitHub has only hobby projects: DaySee.org (one HTML file, no licence, 2017),
  davidnewcomb/dementia-clock (MIT, 2024), WhenLambo2/alzheimer-clock (MIT, 2021), turtlebrain/DementiaClock (no licence, 2026).
  None is in an Indian language. Useful as ideas only.
- Commercial dementia clocks show a weekday plus a period word, for example "Monday Morning" (Alzheimer's Society shop, NV).
- **The data we need already exists in Unicode CLDR** (`common/supplemental/dayPeriods.xml`, permissive Unicode licence):
  - hi and gu: morning 04:00-12:00 (सुबह), afternoon 12:00-16:00 (दोपहर), evening 16:00-20:00 (शाम), night 20:00-04:00 (रात).
  - kn and te: morning 06-12, afternoon 12-18, evening 18-21, night 21-06. ta has 8 periods; ml has its own set.
  - Android exposes ICU from API 24 (`android.icu.text.SimpleDateFormat`, field `FLEXIBLE_DAY_PERIOD_FIELD`).
    Whether Android 8's built-in data gives these periods is NV, so ship a small CLDR-derived table instead.

**Picture and AAC tools**
- Cboard: GPL-3.0, 1.42.5 (2026-09-20), last push 2026-12-20. Web, Android, iOS, Windows; works offline; speaks with device
  voices. String files for hi-IN, bn-BD, ml-IN, mr-IN, ta-IN, ur-PK, mostly machine translated (its README says so).
- Cboard's symbol sets: Mulberry is CC BY-SA 4.0 (usable with attribution). ARASAAC is **CC BY-NC-SA 4.0** (non-commercial: do not bundle).
- Asterics AAC (formerly AsTeRICS Grid): AGPL-3.0, release 2026-12-15, offline support.
- Relevance: the "tap a picture, hear its name" pattern. Copy the pattern, not the GPL or AGPL code.

## 4. Open models and libraries (licence and Indian languages)

**Licence rules that decide everything**
- GPL code linked into our APK makes the whole app GPL. Calling a separately installed engine through Android's
  `TextToSpeech` API does not. Android 11+ needs a `<queries>` entry for `android.intent.action.TTS_SERVICE` to see engines.
- F-Droid: the `NonFreeAssets` anti-feature covers CC NC/ND assets. Non-commercial licences are tolerated only for
  non-functional assets such as artwork and fonts. Voice and speech models are functional, so NC models are likely refused
  (our reading; F-Droid's docs do not mention models). Proprietary libraries are not allowed. Runtime model downloads get `NonFreeNet`.

**Text-to-speech**

| Name | Code licence | Model or voice licence | Indian languages | Size | Last release seen | Safe for MIT + F-Droid? |
|---|---|---|---|---|---|---|
| Android `TextToSpeech` API + Google engine | API is Android; engine closed | Proprietary | Many Indian voices; Google publishes no offline list (NV) | Preinstalled on most phones | NV | Yes, as a separate engine (we only call the API) |
| eSpeak NG (+ F-Droid app) | GPL-3.0+ | Built in (formant, robotic) | as, bn, gu, hi, kn, kok, ml, mr, ne, or, pa, sd, ta, te, ur | APK about 9 MiB | 1.52.0, 2024-12-12; F-Droid, Android 5+ | Yes as a separate engine; never bundled |
| RHVoice | GPL | Per voice | None | NV | 1.18.5, 2026-11-06 | Not useful |
| Piper (OHF-Voice/piper1-gpl) | GPL-3.0+ (old rhasspy/piper was MIT, archived 2025-10-06) | Per voice model card | See the list below | About 63-77 MB a voice | v1.9.2, 2026-12-15 | Engine: separate only. No official Android build |
| sherpa-onnx (k2-fsa) | Apache-2.0; GPL-free since v2.0.0 (PR #4055 removed espeak-ng and piper-phonemize; re-checked) | Per model | Engine APKs carry hi, bn, gu, ne, ur voices; ml as a download | Engine APK about 90-156 MB | v2.0.4, 2026-12-09 (re-checked) | Library: yes, with a free model and a lexicon. Catch: Indic Piper voices need a phonemizer, which is GPL. Indic lexicons NV |
| SherpaTTS (F-Droid) | GPL-3.0 | Downloads Piper or Coqui voices | Whatever the voice offers | NV | 3.5, F-Droid 2026-12-20 | Separate engine, but **Android 10+**, so it misses our Android 8-9 phones |
| AI4Bharat Indic-TTS | MIT | Not stated; trained on IIT Madras data (own licence, NV) | 13, incl. hi, kn, ta, te, ml, mr, bn, gu | About 1.4 GB a language | Checkpoints 2023-01-18 | No: size and unclear licence |
| AI4Bharat Indic Parler-TTS | - | Apache-2.0, gated | 21 official | 0.94 B parameters, about 3.75 GB | HF update 2026-10-06 | No: far too big for 2 GB |
| Meta MMS-TTS | - | **CC-BY-NC 4.0** | hin, ben, guj, kan, mal, mar, tam, tel, pan, ory, asm | About 107 MB via sherpa-onnx | 2023-2024 | **No: non-commercial** |
| Coqui XTTS-v2 | MPL | **CPML, non-commercial** | hi | Large | 2023-12-11 | **No: non-commercial** |
| SYSPIN (IISc) VITS | Coqui | `vits_*` repos tagged MIT | hi, kn, te, bn, mr, gu, mai, bho, mag, hne | NV; needs ONNX export | 2025 | Probably yes; dataset licence and export NV. Best Hindi lead |
| ai4bharat/vits_rasa_13 | - | CC-BY-4.0, gated | 13, but **no hi, no gu** | 40 M parameters | 2024-12-31 | Probably yes after export (NV) |
| Kokoro-82M | Apache-2.0 | Apache-2.0 | Hindi only, quality grade C | About 132 MB int8 | 2025-04-10 | Weights yes; its Hindi uses espeak (GPL) phonemes |

Piper Indian voices, licence from each `MODEL_CARD` in rhasspy/piper-voices:
- **Usable with attribution (CC BY-SA 4.0 data):** gu_IN, kn_IN, ml_IN, mr_IN, ta_IN, te_IN `google-medium`. We re-checked kn_IN.
- **Not usable:** hi_IN `pratham` and `priyamvada` (CC BY-NC-SA 4.0). We re-checked pratham.
- **Unclear, treat as non-free:** hi_IN `rohan`, te_IN `maya`, ml_IN `arjun` and `meera` (IIT Madras or "see URL" licences).
- So **there is no free-licensed Hindi Piper voice** today.

**Speech recognition (only for a later "call Amma" voice command)**

| Name | Licence | Indian models | Size | Last release seen | Safe? |
|---|---|---|---|---|---|
| Vosk | Apache-2.0 code and models | hi `small-hi-0.22` (42 MB, WER 20.9); gu `small-gu-0.42` (100 MB); te small is poor (WER 87.9) | Small model about 300 MB RAM; supports a fixed word list | vosk-android 0.3.75 on Maven, 2025-12-08 | Yes |
| whisper.cpp + Whisper | MIT code and weights | Multilingual; quality varies by language | tiny 75 MiB, about 273 MB RAM | v1.9.6, 2026-11-23 | Yes, but slow and weak for Indic on 2 GB |
| sherpa-onnx ASR | Apache-2.0 | A Bengali zipformer (licence NV); multilingual models | 87-292 MB | v2.0.4 | Yes, for Apache or MIT models |
| AI4Bharat IndicConformer | MIT / CC-BY-4.0 | 22 languages | 600 M parameters | 2026-10-08 | Licence fine; too heavy |

**QR codes**

| Name | Licence | Last release seen | Notes | Safe? |
|---|---|---|---|---|
| ZXing core | Apache-2.0 | 3.6.0, 2026-12-19 | Pure Java; makes and reads codes. README says "maintenance mode" | Yes |
| zxing-cpp (Android wrapper) | Apache-2.0 | 3.2.2, 2026-12-10 | CameraX scanner, minSdk 21, actively maintained | Yes |
| zxing-android-embedded | Apache-2.0 | 4.3.0, 2021-10-25 | Dormant | Yes, but stale |
| Google ML Kit barcode | Proprietary | 17.3.0 | Needs Google libraries | No (F-Droid rejects it) |

## 5. Design guidance turned into numbers

| Metric | Threshold | Source | Verified? |
|---|---|---|---|
| Main choices per screen | **5 or fewer**; extras under "more"; the main feature much bigger | W3C COGA "Making Content Usable", pattern 4.6.3 Avoid Too Much Content (Working Group Note, 29 Apr 2021) | Yes |
| Functions in a simple app | 3 to 6 | COGA 4.9.3 Support Simplification | Yes |
| Working memory | 1-3 items for some users; 7 on average | COGA section 2.2 and Objective 6 | Yes |
| Choice time | RT = a + b·log2(n+1). Going from 4 to 6 options adds about 21% decision time | Hick 1952; Hyman 1953 | Citations yes; the formula form is from secondary sources |
| Working memory capacity | About 4 chunks (3-5); Miller's 7±2 is the older figure | Cowan 2001; Miller 1956 | Yes (abstracts) |
| Text contrast | 4.5:1 (AA), **7:1 (AAA)**; large text 3:1 and 4.5:1 | WCAG 2.2 SC 1.4.3, 1.4.6 (Recommendation, 12 Dec 2024) | Yes |
| Large text | 18 pt, or 14 pt bold (Android: 18 sp, or 14 sp bold) | WCAG 2.2 glossary; Android accessibility guide | Yes |
| Non-text contrast | 3:1 for control edges and states | WCAG 2.2 SC 1.4.11 | Yes |
| Target size | 24×24 CSS px (AA); **44×44 CSS px (AAA)** | WCAG 2.2 SC 2.5.8, 2.5.5 | Yes |
| Android target | 48×48 dp, "about 9 mm"; 8 dp gaps | Android accessibility guide; Google Accessibility Help 7101858 | Yes |
| Apple control | 44×44 pt default | Apple HIG, Accessibility | Yes |
| Older adults, phone taps | **>14 mm** (97% accuracy); swipes ≥17.5 mm; spacing made no difference | Leitão & Silva 2012, 40 adults aged 65-95 | Yes |
| Motor impairment | Gains stop at **20 mm** for others; motor-impaired users kept gaining up to 30 mm | Chen et al. 2013, Applied Ergonomics 44 | Abstract |
| Motor impairment | Targets ≥18 mm | Findlater et al. 2017, CHI | Yes |
| Older adults, kiosk | 16.5 mm; 19.05 mm for low dexterity | Jin, Plocher & Kiff 2007 | NV (secondary sources disagree) |
| Older adults | 20 mm rounded-square button | Yu et al. 2022, IJERPH 19:2391 | Yes |
| Down syndrome gestures | Tap and touch-and-hold work; double-tap, drag, pinch and rotate fail; 39.2% gesture success overall | Martin-Gutierrez & Del Rio Guerra 2021, Sensors 21:1328 | Yes |
| Mild learning disability | 6 of 8 could not swipe a gallery; off-screen photos were picked 2 of 18 times | Williams & Shekhar 2019, Educ Sci 9:263 | Yes |
| Dementia and touchscreens | Usable alone; large elements, few steps, instant feedback; resting hands cause stray touches. No mm figures | Joddrell & Astell 2016, JMIR Rehabil Assist Technol | Yes |
| Easy Read | Arial **14** minimum; one idea per sentence; picture beside text; same picture for the same thing; no picture backgrounds; digits, not words; **dates in full** ("Tuesday 13 October") | Inclusion Europe "Information for all" | Yes |
| Learning disability | 12 pt minimum, key information 14 pt; picture beside the text it explains | Mencap "Am I making myself clear?" | Yes |
| Dementia documents | Arial 14 minimum; photos of real things work better than cartoons | Alzheimer's Society, tips for dementia-friendly documents | Yes |
| Dementia writing | Photos, not cartoons; no text over pictures; one column | DEEP "Writing dementia-friendly information" (2013) | Advice yes; its pt sizes NV |
| Older readers, screen | 16 px minimum, 19 px for older users; line height 130-150% | HHS Health Literacy Online | Yes |
| Older adults, print | 16-18 pt or larger | CDC Health Literacy, older adults | Yes |
| Dementia contrast | ≥30-point light reflectance difference between key surfaces | DSDC Stirling, dementia design toolkit | Yes |
| Dementia orientation | Clocks with a large display of day, date and time; signs with words plus a picture; avoid bold patterns | NHS dementia home environment (reviewed 23 Jan 2025); Alzheimer's Society booklet 819 | Yes |
| Timing | No time limit, or a ≥20 s warning to extend | WCAG 2.2 SC 2.2.1 | Yes |
| Moving content | Anything moving for >5 s must be pausable; ≤3 flashes a second | WCAG 2.2 SC 2.2.2, 2.3.1 | Yes |
| Authentication | No memory or puzzle test to unlock | WCAG 2.2 SC 3.3.8 | Yes |

No study gave a target size in mm for dementia or intellectual disability. The mm figures come from older and motor-impaired adults.

**EasyHome design metrics derived from the table** (our derivation, to be tested with users):

| # | Metric | Pass bar |
|---|---|---|
| M1 | Choices on home | 4 by default, 5 at most, on one screen; no second page |
| M2 | Tile size | Short side ≥20 mm (about 126 dp, since 1 dp = 0.159 mm), aim for 25 mm. Check real mm with `xdpi`/`ydpi`, not dp alone |
| M3 | Tile gap | ≥3 mm |
| M4 | Gestures | Single tap only on home. No swipe, pinch or double-tap. Repeated taps count once |
| M5 | Contrast | Text ≥7:1; tile edges and pressed state ≥3:1; names on a solid band, never over the photo |
| M6 | Text | Nothing under 18 sp; names ≥24 sp; day and date are the largest text; layout survives 200% font scale |
| M7 | Today bar | Always visible: weekday + period word + date with the month as a word; time in digits; no seconds |
| M8 | Recognition | Real photos of real people; spoken name on tap; the same photo always means the same person |
| M9 | Calm | No badges, pop-ups, wallpapers, auto-reordering, animations or timeouts |
| M10 | Exit | Zero accidental exits in 2 weeks; carer exits with a PIN in ≤3 steps; no memory test for the user |
| M11 | Task | 8 of 10 users call a named person unaided within 60 s (README target) |
| M12 | Setup | Carer finishes setup in ≤10 minutes without a manual (README target) |
| M13 | Device | Android 8.0, 2 GB RAM, fully offline; cold start to home ≤2 s (our proposed target, not from a source) |

## 6. Feature matrix

Key: **Y** yes. **P** partly. **N** not found in the listing, README, code strings or screenshots we read. **?** not verified.

Columns: A big photo call tiles · B one-tap call from home · C day/date/time in words, always visible · D time-of-day cue ·
E carer PIN lock · F blocks exit/uninstall · G remote/QR config · H SOS with location · I quiet, no notifications ·
J voice labels · K Indian languages · L offline · M free · N open source · O maintained (release or commit in 2026)

| Product | A | B | C | D | E | F | G | H | I | J | K | L | M | N | O |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| BaldPhone | P | P | N | N | N | N | N | P | P | P | P (hi) | Y | Y | Y | N |
| Senior Launcher | Y | P (2 taps) | N | N | N | N | N | P (no location) | N | N | N | Y | Y | Y | N |
| Easy-phone | ? | ? | N | N | N | N | N | N | N | N | ? | Y | Y | Y | N |
| Fossify Launcher | N | N | P | N | N | N | N | N | N | N | Y | Y | Y | Y | Y |
| Simple Launcher (SMT) | N | N | P | N | N | N | N | N | N | N | ? | Y | Y | Y | N |
| Olauncher | N | N | P (text) | N | N | N | N | N | N | N | P (hi) | Y | Y | Y | Y |
| KISS | N | P (search) | N | N | N | N | N | N | N | N | P | Y | Y | Y | Y |
| Lawnchair | N | N | ? | N | N | N | N | N | N | N | Y | Y | Y | Y | Y |
| Neo Launcher | N | N | ? | N | N | N | N | N | N | N | ? | Y | Y | Y | P |
| Senioren Launcher | ? | ? | Y | P (weather by day part) | Y | ? | Y (SMS) | Y | P (badges) | P | N | P | Y | Y | Y |
| SemplicePhone | P (icon, not photo) | Y | Y | P (spoken) | ? | P | Y (server) | Y | P | Y | N | P | Y | Y | Y |
| Headwind MDM | N | N | N | N | Y | Y | Y (server) | N | P | N | ? | N | Y | Y | Y |
| BIG Launcher | ? | ? | ? | ? | Y | ? | P | Y | ? | ? | ? | ? | N | N | Y |
| Samsung Easy mode | N | N | ? | N | N | N | N | ? | N | N | ? | Y | P | N | Y |
| Pixel Simple View | N | P | ? | N | N | N | N | ? | N | N | ? | Y | P | N | Y |
| iOS Assistive Access | P | ? | ? | N | Y | Y | N | P | ? | ? | ? | Y | P | N | Y |
| Doro / emporia | ? | ? | ? | ? | ? | ? | ? | P | ? | ? | ? | Y | N | N | Y |
| GrandPad | ? | ? | ? | ? | ? | ? | Y | ? | ? | ? | N | N | N | N | ? |

Reading the matrix: **no product has Y for both C (today in words) and K (Indian languages)**. No free product has Y for E, F and G together.

## 7. Heuristic head-to-head (expert review, not a user study)

We scored the five most relevant open-source products against a rubric built from section 5. One reviewer scored each from
its listing, README, strings and its own screenshots. Contrast and size were judged by eye from screenshots, assuming a phone
about 68 mm wide; they were not measured. Treat each score as ±1.

| # | Criterion (source) | 5 means | 1 means |
|---|---|---|---|
| R1 | Choice load (COGA 4.6.3; Hick) | ≤5 choices, one screen | >15 choices, pages or search |
| R2 | Target size (Leitão & Silva; Chen; WCAG 2.5.5) | Tiles ≥20 mm | Icons <10 mm |
| R3 | No reading needed (COGA 4.2.7; Alzheimer's Society) | Real photos plus spoken names | Text labels only |
| R4 | Orientation (NHS; Inclusion Europe) | Weekday, period word, full date and time, always visible | Status-bar time only |
| R5 | Calm and stable (COGA 4.5.1, 4.6.1; Williams & Shekhar) | No pages, badges or wallpaper | Swipe pages, badges, busy wallpaper |
| R6 | Mistakes and exit (COGA 4.5.2; Joddrell & Astell) | Carer PIN, exit-proof, always one tap to home | Easy to leave or break |
| R7 | Contrast and text (WCAG 1.4.6) | Large dark-on-light text, solid colours | Small text over photos |
| R8 | Carer setup and help (COGA 4.8.1; README ≤10 min) | Guided or remote setup | Manual Android settings |
| R9 | Fit for our user (Android 8, 2 GB, offline, Indian languages, maintained) | All five | One or none |

| Product | R1 | R2 | R3 | R4 | R5 | R6 | R7 | R8 | R9 | Total /45 |
|---|---|---|---|---|---|---|---|---|---|---|
| SemplicePhone | 3 | 5 | 3 | 4 | 3 | 4 | 4 | 5 | 1 | **32** |
| Senioren Launcher | 4 | 5 | 3 | 4 | 3 | 4 | 3 | 4 | 1 | **31** |
| Senior Launcher | 5 | 4 | 4 | 1 | 3 | 2 | 2 | 3 | 2 | **26** |
| BaldPhone | 1 | 4 | 2 | 2 | 2 | 3 | 4 | 3 | 2 | **23** |
| Fossify Launcher | 2 | 2 | 2 | 2 | 2 | 1 | 2 | 2 | 4 | **19** |
| EasyHome v1 target | 5 | 5 | 5 | 5 | 5 | 5 | 5 | 4 | 5 | **≥43** |

Why the scores, briefly:
- **SemplicePhone**: the best design overall. Big time with "Domenica 29 novembre", large tiles, reads tiles aloud, announces
  calls, floating Home button, family portal. It loses on two pages, a missed-calls list and weather on home, person icons
  instead of photos, and Android 10+ with no Indian language.
- **Senioren Launcher**: 6 big emoji tiles, big time with weekday and date, PIN-locked settings, SOS with GPS. It loses on an
  unread badge and a visible gear on home, grey date on navy, generic icons, and Android 14+.
- **Senior Launcher**: the right idea (Call, Images, then photos of people) and zero setup (contacts with photos become tiles).
  It loses on two taps to call, no date, small capitals on a pink landscape wallpaper, English and German only, and no release since 2019.
- **BaldPhone**: big, high-contrast tiles and an SOS page with photos. But it has 12 tiles a page, 5 swipe pages, five status
  icons, digital time only, no settings PIN that we could find, and no release since 2020.
- **Fossify Launcher**: well maintained, Android 8+, eight Indian-language string sets. But it is a normal launcher: small icons,
  wallpaper, folders, a short date, no lock.
- **The pattern**: the two best-designed launchers are new and exclude our phones and languages. The ones that run on our phones
  are unmaintained or not designed for cognition.

## 8. Gaps none of them close (ranked)

1. **"Today" without reading, in Indian languages.** No product shows weekday + time-of-day word + full date, and speaks it on tap,
   in Hindi or a regional language. CLDR already has the period words (सुबह, दोपहर, शाम, रात); nobody uses them.
2. **Exit-proofing a used phone without IT skills.** A real lock needs device-owner mode, which needs a factory reset (or no
   accounts) plus adb or QR enrolment. No free launcher guides a family carer through this or offers a sensible lesser lock.
3. **Free offline voice labels on Android 8.** There is no free-licensed Hindi Piper voice; eSpeak NG is robotic; SherpaTTS needs
   Android 10; the Google engine is closed. Nobody uses the carer's own recorded voice, which needs no TTS at all.
4. **One tap from a real photo to a call.** Only Senior Launcher uses photos, and it takes two taps. The others use icons or emoji.
5. **Carer setup with no server and no internet.** Remote config elsewhere needs SMS commands, a self-hosted server or a paid
   cloud. Nobody offers a signed QR code made on the carer's own phone.
6. **Calm by default.** Badges, missed-call panels, weather, wallpapers and a pullable notification shade appear in every product
   except device-owner kiosks.
7. **Low-end fit with active maintenance.** Maintained senior launchers need Android 10+ or 14+. The Android 5-8 ones stopped in 2019-2022.
8. **Evidence.** None publishes usability results with people with intellectual disability or dementia.

## 9. Recommendations for EasyHome

**Build (our own code, MIT)**
- One home screen with no pages: the today bar on top, 4 photo tiles (5 at most, COGA 4.6.3), SOS as a separate held control.
  Allow 6 tiles only as a carer choice that we log as breaking M1.
- Today bar: "सोमवार · सुबह" on line one, "21 दिसंबर 2026" on line two, time in digits, and a sun or moon picture. Tap to hear it.
  Ship a CLDR-derived period table per language so Android 8 behaves like Android 15.
- Voice labels in this order: (1) the carer records each name ("Amma") on the phone, stored as a small audio file; (2) the system
  `TextToSpeech` engine; (3) a clear prompt to install eSpeak NG from F-Droid when no Indian voice exists. Pre-render fixed UI
  phrases at build time only once a free voice and a free phonemizer are confirmed.
- Lock in layers:
  - Level 1 (any phone): default home app; a PIN-gated carer area (long-press plus PIN, never shown to the user); Back and Home
    always return to EasyHome; our own UI shows no badges.
  - Level 2 (optional): screen pinning, explained honestly as "anyone who knows the gesture can exit".
  - Level 3 (best): device-owner mode with lock task, set up by a guided adb or QR flow on a reset phone. Use
    `addPersistentPreferredActivity`, `setLockTaskPackages`, `setLockTaskFeatures` (no notification shade) and restrictions such
    as `DISALLOW_SAFE_BOOT` and `DISALLOW_FACTORY_RESET`. Uninstall blocking through `DevicePolicyManager` is still to be checked.
  - Exit like Assistive Access: a carer gesture plus PIN, with emergency calls always allowed.
- Signed QR setup: the carer's phone makes a QR code holding a signed JSON layout (contacts, photo references, language). No server.
- SOS: hold for 2-3 s, a cancellable countdown, then call contacts in turn and send an SMS with the last known location. BIG
  Launcher, SemplicePhone and Senioren Launcher share this pattern. Say clearly that it is not an emergency service.

**Reuse upstream instead of building**
- The Android `TextToSpeech` API with any installed engine; eSpeak NG (GPL) only as a separate app.
- ZXing core (Apache-2.0, 3.6.0) to make codes; zxing-cpp (Apache-2.0, 3.2.2) to scan them.
- Unicode CLDR day periods and ICU date formatting for every language.
- Later: Vosk `small-hi` (Apache-2.0, 42 MB) with a fixed list of contact names; sherpa-onnx (Apache-2.0) with the Piper
  `google-medium` voices (CC BY-SA 4.0) for kn, ml, mr, ta, te and gu once the phonemizer licence is solved; SYSPIN's MIT voices for Hindi.
- Mulberry symbols (CC BY-SA 4.0) for non-person tiles such as Camera and Photos.
- Patterns, not code: Senior Launcher's "a contact with a photo becomes a tile"; SemplicePhone's floating Home button and
  "Calling Maria" announcement; BaldPhone's accidental-touch guard; Assistive Access's passcode exit with an emergency bypass.
- Device-owner references: Android's dedicated-devices docs, Test DPC (Apache-2.0), Headwind MDM (Apache-2.0).

**Avoid**
- Forking Fossify Launcher or Simple Launcher, which our README now lists as a base: both are GPL-3.0 and would end the MIT
  licence. Lawnchair is Apache-2.0 but a heavy Launcher3 fork; a small Compose home activity suits 2 GB phones better.
- Linking the Piper engine (GPL), the Piper Hindi voices (NC or unclear), Indic-TTS (1.4 GB a language, unclear licence),
  MMS-TTS and XTTS (non-commercial), Indic Parler-TTS (3.75 GB), ARASAAC symbols (NC) and Google ML Kit (proprietary).
  The README's "Piper/IndicTTS" technical direction should change to match.
- Search or typing (KISS), text-only lists (Olauncher), swipe pages (BaldPhone), double-tap, pinch and drag.
- Wallpapers, cartoons, avatars, badges, weather and missed-call lists on the home screen.
- Any network dependency on the core path (calling, the today bar, the lock).

## 10. Sources

Launchers and kiosk mode
- https://github.com/UriahShaulMandel/BaldPhone ; https://f-droid.org/en/packages/com.bald.uriah.baldphone/
- https://github.com/tobihille/SeniorLauncher ; https://f-droid.org/en/packages/de.nodomain.tobihille.seniorlauncher/
- https://f-droid.org/en/packages/com.hos_dvk.easyphone.full/ ; https://github.com/handyopensource/HOSDVK-EasyPhone
- https://github.com/FossifyOrg/Launcher ; https://f-droid.org/en/packages/org.fossify.home/
- https://github.com/SimpleMobileTools/Simple-Launcher ; https://github.com/tanujnotes/Olauncher ; https://github.com/Neamar/KISS
- https://github.com/LawnchairLauncher/lawnchair ; https://github.com/NeoApplications/Neo-Launcher
- https://github.com/cma58/senioren-launcher ; https://github.com/francescosorzini-dev/SemplicePhone
- https://github.com/h-mdm/hmdm-android ; https://github.com/googlesamples/android-testdpc
- https://search.f-droid.org/?q=senior ; https://search.f-droid.org/?q=elderly ; https://search.f-droid.org/?q=dementia ; https://search.f-droid.org/?q=kiosk
- https://developer.android.com/work/dpc/dedicated-devices/lock-task-mode ; https://developer.android.com/work/dpc/dedicated-devices/cookbook

Closed comparators
- http://biglauncher.com/ ; https://www.howtogeek.com/261843/how-to-simplify-any-android-phone-for-your-tech-unsavvy-friends-and-relatives/
- https://www.appbrain.com/app/com.senior_safety_phone
- https://www.samsung.com/ae/support/mobile-devices/using-easy-mode-on-my-samsung-phone ; https://sammobile.com/news/one-ui-tip-turn-on-easy-mode-samsung-galaxy-phone
- https://support.google.com/pixelphone/answer/15683160 ; https://www.androidauthority.com/pixel-simple-view-3505692/
- https://support.apple.com/guide/assistive-access-iphone/devdedddc678/ios ; https://support.apple.com/en-in/guide/assistive-access-iphone/welcome/ios
- https://www.doro.com/en-gb/support/common-questions/response-by-doro/ ; https://www.emporiamobile.com/en-fi/products/pure-lte
- https://www.consumercellular.com/blog/?p=5416 ; https://reviewed.com/accessibility/content/grandpad-review-price-tablet-for-seniors-accessible

Day clocks, AAC and CLDR
- https://github.com/unicode-org/cldr/blob/main/common/supplemental/dayPeriods.xml ; https://developer.android.com/reference/android/icu/text/SimpleDateFormat
- https://github.com/cboard-org/cboard ; https://github.com/asterics/Asterics-AAC ; https://shop.alzheimers.org.uk/products/dual-display-dementia-day-clock
- https://github.com/Danny-Engelman/DaySee.org ; https://github.com/davidnewcomb/dementia-clock

Models and libraries
- https://developer.android.com/reference/android/speech/tts/TextToSpeech ; https://f-droid.org/docs/Anti-Features/ ; https://f-droid.org/docs/Inclusion_Policy/
- https://github.com/espeak-ng/espeak-ng ; https://f-droid.org/en/packages/com.reecedunn.espeak/ ; https://github.com/RHVoice/RHVoice
- https://github.com/OHF-Voice/piper1-gpl ; https://github.com/rhasspy/piper ; https://huggingface.co/rhasspy/piper-voices
- https://github.com/k2-fsa/sherpa-onnx (PR #4055, releases) ; https://f-droid.org/en/packages/org.woheller69.ttsengine/
- https://github.com/AI4Bharat/Indic-TTS ; https://huggingface.co/ai4bharat/indic-parler-tts ; https://huggingface.co/ai4bharat/vits_rasa_13
- https://huggingface.co/facebook/mms-tts-hin ; https://huggingface.co/coqui/XTTS-v2 ; https://huggingface.co/SYSPIN ; https://huggingface.co/hexgrad/Kokoro-82M
- https://alphacephei.com/vosk/models ; https://github.com/ggml-org/whisper.cpp ; https://github.com/AI4Bharat/IndicConformerASR
- https://github.com/zxing/zxing ; https://github.com/zxing-cpp/zxing-cpp ; https://github.com/journeyapps/zxing-android-embedded ; https://developers.google.com/ml-kit/vision/barcode-scanning/android

Design guidance
- https://www.w3.org/TR/coga-usable/ ; https://www.w3.org/TR/WCAG22/
- https://developer.android.com/guide/topics/ui/accessibility/apps ; https://support.google.com/accessibility/android/answer/7101858 ; https://developer.apple.com/design/human-interface-guidelines/accessibility
- Leitão & Silva 2012: https://mural.maynoothuniversity.ie/6045/ ; Chen et al. 2013: https://doi.org/10.1016/j.apergo.2012.08.004 ; Findlater et al. 2017: https://doi.org/10.1145/3025453.3025603
- Jin et al. 2007: https://doi.org/10.1007/978-3-540-73279-2_104 ; Yu et al. 2022: https://doi.org/10.3390/ijerph19042391
- Martin-Gutierrez & Del Rio Guerra 2021: https://doi.org/10.3390/s21041328 ; Williams & Shekhar 2019: https://doi.org/10.3390/educsci9040263 ; Joddrell & Astell 2016: https://doi.org/10.2196/rehab.5788
- Hick 1952: https://doi.org/10.1080/17470215208416600 ; Hyman 1953: https://doi.org/10.1037/h0056940 ; Miller 1956: https://doi.org/10.1037/h0043158 ; Cowan 2001: https://doi.org/10.1017/S0140525X01003922
- https://www.inclusion-europe.eu/wp-content/uploads/2017/06/EN_Information_for_all.pdf
- Mencap (NHS-hosted copy): https://www.elft.nhs.uk/sites/default/files/2022-03/Am%20I%20Making%20Myself%20Clear%20-%20Mencap%27s%20Guidelines%20for%20Accessible%20Writing.pdf
- https://www.alzheimers.org.uk/dementia-professionals/dementia-experience-toolkit/real-life-examples/tips-dementia-friendly-documents
- https://www.alzheimers.org.uk/sites/default/files/migrate/downloads/making_your_home_dementia_friendly.pdf
- DEEP guide: https://greatermanchester.communitypharmacy.org.uk/wp-content/uploads/sites/118/2017/09/DEEP-Guide-Writing-dementia-friendly-information.pdf
- https://dementia.stir.ac.uk/newsblog/dementia-design-toolkit-lrvs ; https://www.nhs.uk/conditions/dementia/living-with-dementia/home-environment/
- https://odphp.health.gov/healthliteracyonline/2016/display/section-3-3/ ; https://www.cdc.gov/health-literacy/php/older-adults/understanding-challenges.html
