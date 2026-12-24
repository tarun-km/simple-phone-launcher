# EasyHome Launcher

**A calm Android home screen for people with dementia, intellectual disability, low vision or a tremor.** Family faces, today in words, and one big Help button. A carer sets it up once, behind a PIN.

![Four EasyHome screens: the memory layout, the pictures layout waiting for a second tap, the high-contrast layout and the calling screen](docs/images/hero.jpg)

### [Download the APK](https://github.com/tarun-km/simple-phone-launcher/releases/latest/download/EasyHome.apk) · [All releases](https://github.com/tarun-km/simple-phone-launcher/releases) · [Set it up](#set-it-up-in-five-minutes)

Free forever, 2 MB, Android 8 and later. No account, no ads, no internet permission: the app cannot send your data anywhere.

> **Status: early release (0.2).** It works on an Android 16 emulator, but has not yet been tested on real low-end phones or with disabled people and their carers. Try it with the person beside you first, and [tell us what happened](https://www.linkedin.com/in/tarun-km). It is not an emergency service.

## One phone, five different people

The screen is chosen for the person, not themed. Each profile changes how many choices there are, how tiles open, and what is said out loud. Low vision, tremor, not reading and hearing loss can be added to any of them.

![The same home screen in five profiles](docs/images/profiles.jpg)

| Profile | For | What changes |
|---|---|---|
| **Memory** | Dementia, memory loss | 4 tiles, the day in words with a matching sky, a day route, repeat taps ignored |
| **Pictures** | Intellectual disability, not reading | Tap once to hear the name, tap again to open |
| **Large** | Low vision | White on black, one column, [Atkinson Hyperlegible](https://www.brailleinstitute.org/freefont/) letters |
| **Steady** | Tremor, weak hands | Press and hold to open, wide gaps, shaky double taps ignored |
| **Simple** | An older person who wants a calm phone | Up to 6 tiles, a big clock, nothing else |

## What it does

- **Call by face.** One tap on a photo. A two-second "Calling Priya" screen with a big Stop turns a wrong tap into nothing at all.
- **Know what day it is.** Weekday, part of the day, time and date, always there. The sky follows the hour. Tap it and the phone says it.
- **Names in your voice.** Record "Priya" the way you say it at home. It needs no speech engine, which matters because cheap phones rarely have an offline Hindi or Kannada voice.
- **Everything on one screen.** Nothing to scroll for, ever. A layout solver proves it for every profile on ten screen sizes.
- **Hard to leave by accident.** Back does nothing, Home returns here, bars are hidden, settings are behind a 3-second hold and a PIN.
- **English, Hindi and Kannada.** The last two are first drafts and need native speakers.

![Morning, afternoon, evening and night](docs/images/day.jpg)
![Hindi and Kannada home screens](docs/images/languages.jpg)

### Help that tells the truth

Hold Help for three seconds. Everyone on the list gets a text with a map link, and the first person is called. "Sent" appears only when the mobile network confirms it. The third phone below had no signal, and says so.

![Holding Help, texts confirmed, and texts that failed because there was no signal](docs/images/help.jpg)

### For the carer

See the person's real screen in every profile before choosing. Watch how it is going with numbers that stay on the phone. Try two layouts on alternate days and keep the one *this* person finds easier.

![Carer settings, profile picker, insights and layout trial](docs/images/carer.jpg)

An old tablet makes a good wall clock that can also call home:

![EasyHome on a tablet](docs/images/tablet.jpg)

*People in the screenshots are drawings. The usage numbers are made up.*

## Set it up in five minutes

1. On the phone, open the [download link](https://github.com/tarun-km/simple-phone-launcher/releases/latest/download/EasyHome.apk). Android asks you to allow installs from your browser; allow it for this one file.
2. Open EasyHome and follow the eight steps: name, profile, family, help contacts, PIN, home screen.
3. Hand it over and make the first call together.

**To open settings later:** press and hold the date card for 3 seconds, then enter the PIN.
**To go back to the old home screen:** Settings, Safety and lock, Choose home screen.
**To set up a second phone:** Settings, Share setup, then scan the QR code or send the link. The link contains phone numbers, so send it only to family.

## How well does it do its job?

| Goal | Where we are |
|---|---|
| 8 in 10 people call a named relative unaided within a minute | **Not tested yet.** The app measures it on the phone, in Insights |
| Carer finishes setup in under 10 minutes without a manual | A scripted run took about 3.5 minutes. Not tested with carers |
| No accidental exits in two weeks for 8 in 10 people | **Not tested yet.** Counted in Insights |
| Meets published accessibility guidance | 16 measurable rules checked by unit tests for every profile: [design metrics](docs/DESIGN-METRICS.md) |

## How it compares

We reviewed the open-source launchers closest to this need. This is an expert review by one reviewer, not a user study: [full comparison, sources and method](docs/research/landscape.md).

- The best designed ones, SemplicePhone and Senioren Launcher, need Android 10 or 14 and have no Indian language.
- The ones that run on older phones, BaldPhone and Senior Launcher, have not been released since 2019-2020.
- We found none that speaks the weekday, part of day and date in an Indian language, or plays names in a carer's own voice.

## Not done yet

- Real phones and real people. This comes before any new feature.
- Strong lock (Android device owner) is built but untested. It needs a computer and a freshly reset phone.
- Setup links carry a checksum against damage, not a signature. Applying one on a phone with a PIN asks for the PIN.
- Scanning a setup code inside the app; for now the phone's own camera or a link does it.
- Notifications are hidden, not blocked, unless strong lock is on.

## Build it

JDK 17 to 25 and the Android SDK (platform 37.2).

```
./gradlew :core:test            # rules, layout, metrics, links, PIN, SOS text
./gradlew :app:assembleDebug
```

`:core` is plain Kotlin with no Android in it, so every rule about people is tested in seconds. `:app` draws it. See [ARCHITECTURE.md](docs/ARCHITECTURE.md) and [DESIGN.md](docs/DESIGN.md).

---

# Why this project exists

Part of the **[Open-Source Arena](https://github.com/tarun-km/opensource-arena)**: free, open-source tools that help disabled people live independently. Read [why this exists](ABOUT.md).

## At a glance

| Metric | Value |
|---|---|
| Problems solved | 5 |
| Highest priority | 80/125 |
| Average severity / reach / feasibility | 3.8 / 4.6 / 4.2 (out of 5) |
| How well existing tools cover it | 2.0/5 on average (lower = bigger gap) |
| People it serves | Dementia, Intellectual disability |
| India-specific problems | 0 of 5 |
| Estimated effort for v1 | M (1-3 months) |
| Problems backed by published sources | 4 of 5 (3 citations) |

## Who it is for

A 35-year-old man with Down syndrome or moderate ID in Bengaluru, or a 72-year-old with mild dementia, using a hand-me-down 6,000-rupee Android phone; a family member sets it up once

## The one job it must do flawlessly

Let the person call family, see photos and know today's day and date without ever getting lost in a menu

## Version 1

- Home screen of 4-6 large photo/icon tiles (call a person, camera, photos, one chosen app)
- Big always-visible day, date and time of day in words and icon, in the local language
- Carer lock: PIN-protected setup, hides everything else, blocks accidental uninstall/settings
- Remote configuration by a carer via QR/link (add contact tile, change layout)
- One-tap SOS tile calling chosen contacts and sending location
- Quiet mode: no notification clutter, no pop-ups

**Deliberately not in v1:**

- iOS (Assistive Access already exists)
- Full app store
- GPS tracking of the user
- Own video-call client

## Usability bar (non-negotiable)

- Runs on Android 8+ with 2 GB RAM
- No reading required: photos and voice labels
- Hard to exit accidentally, easy for a carer to exit
- Fully offline
- Hindi and regional languages, voice labels via offline TTS

## How we will know it works

Success is measured with real users, not demos:

- 8 of 10 users with moderate ID or mild dementia place a call to a named family member unaided within 1 minute
- Carer completes setup in under 10 minutes without a manual
- Zero accidental exits in a 2-week trial for 8 of 10 users

## Why people will use it

Doro/Emporia need new hardware and iOS Assistive Access needs an iPhone; stock Android has no good free simple mode and launchers like BIG Launcher are English-first and paid.

## What exists today, and the gap

| Problem | Best existing solution | Covers it | What is still missing |
|---|---|---:|---|
| COG-010 Dementia-friendly simple phone | Doro and Emporia phones (paid hardware), iOS Assistive Access, BIG Launcher (paid) | 2/5 | Free simple launcher on cheap Android with carer lock, local languages and date display |
| COG-011 Easy-to-use phone for intellectual disability | iOS Assistive Access, picture apps such as Pictello (iOS) | 2/5 | Free Android picture-based simple phone for ID |
| COG-012 Gentle cognitive aids on cheap Android phones | Android Go phones, generic simple launchers | 2/5 | Calm, offline, no-reading cognitive mode |
| COG-033 Knowing today's date and time | Dementia clocks (paid hardware), digital calendar clocks | 2/5 | Free always-on 'today' display on a phone or old tablet |
| COG-020 Overwhelming cluttered app interfaces | iOS Assistive Access, BIG Launcher, simple launchers | 2/5 | Free Android declutter mode with carer control |

We only build where a real gap remains. If you know a free, working solution we missed, please [tell us on LinkedIn](https://www.linkedin.com/in/tarun-km): we would rather point people to it than duplicate it.

## Problems this project solves

Each row is also an open issue you can pick up.

| ID | Problem | Group | Severity | Reach | Feasibility | Priority | Existing solution covers it | Verdict |
|---|---|---|---:|---:|---:|---:|---:|---|
| [COG-010](docs/problems/COG-010.md) | Dementia-friendly simple phone | Dementia | 4/5 | 4/5 | 5/5 | **80**/125 | 2/5 | Build |
| [COG-011](docs/problems/COG-011.md) | Easy-to-use phone for intellectual disability | Intellectual disability | 4/5 | 4/5 | 5/5 | **80**/125 | 2/5 | Build |
| [COG-012](docs/problems/COG-012.md) | Gentle cognitive aids on cheap Android phones | Intellectual disability | 4/5 | 5/5 | 4/5 | **80**/125 | 2/5 | Build |
| [COG-033](docs/problems/COG-033.md) | Knowing today's date and time | Dementia | 3/5 | 5/5 | 5/5 | **75**/125 | 2/5 | Build |
| [COG-020](docs/problems/COG-020.md) | Overwhelming cluttered app interfaces | Intellectual disability | 4/5 | 5/5 | 2/5 | **40**/125 | 2/5 | Build |

Scores are 1 to 5 and are researcher judgements, not measurements. Priority = severity x reach x feasibility (max 125).

## How it reaches people

F-Droid, Play Store; day centres, special schools, memory clinics; picture-PDF setup guide for carers.

## Technical direction

Kotlin and Jetpack Compose, written from scratch to stay MIT and light. Speech uses the phone's own offline engine or the carer's recordings; setup is shared as a link or QR code.

**Uses:** [ZXing](https://github.com/zxing/zxing) (Apache-2.0) for QR codes, [Urbanist](https://github.com/coreyhu/Urbanist) and [Atkinson Hyperlegible](https://www.brailleinstitute.org/freefont/) (both SIL OFL, see [licenses](licenses)).

**Looked at and not used:** Fossify and Simple Launcher are GPL-3.0, so forking them would end the MIT licence. The Piper engine is now GPL and its Hindi voices are non-commercial or unclear. Details in the [research](docs/research/landscape.md).

## Risks

Android OEM battery and kiosk quirks; Play policy on lock-task apps; carers having to configure.

## Validate with

Special-school teachers, day-centre staff, ARDSI caregivers, adults with ID via Enable India

## Citations

1. <https://www.w3.org/WAI/cognitive>
2. <https://www.w3.org/TR/coga-usable/Overview-mutiple-pages.html>
3. <https://www.who.int/news-room/fact-sheets/detail/dementia>

Market context for assistive technology (prices, market sizes, WHO access figures) is in the hub: [market-context.md](https://github.com/tarun-km/opensource-arena/blob/main/research/market-context.md).

## Contributing

Everyone is welcome: fork this repo, create your own branch, and send a pull request. I am open to changes to anything here, including the scope and the design, as long as it serves the people this is for. If you live with the disability this project serves, your feedback matters most. See [CONTRIBUTING.md](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md).

## Disclaimer

This is an early release that has not been tested with disabled people yet. The problem statements were researched with AI-assisted web research; unsourced entries and verdicts about existing tools are researcher judgement and may be wrong. It is not a medical device or an emergency service, and nothing here should be relied on for health or safety until it has been tested with real users and qualified professionals. Product names mentioned belong to their owners. Full disclaimer: [ABOUT.md](ABOUT.md#disclaimer-these-projects-belong-to-everyone).

## Licence

[MIT](LICENSE). Free for everyone, forever.
