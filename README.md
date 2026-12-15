# EasyHome Launcher

> A free Android launcher that turns any phone into a calm, picture-based phone with 4-6 big buttons, a big 'today' date and time, and settings locked by a carer.

Part of the **[Open-Source Arena](https://github.com/tarun-km/opensource-arena)**: free, open-source tools that help disabled people live independently. Read [why this exists](ABOUT.md).

Status: **Build**: a real gap remains, and this project designs and builds the answer.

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

We only build where a real gap remains. If you know a free, working solution we missed, please open an issue: we would rather point people to it than duplicate it.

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

Kotlin Android launcher with lock-task/Device Policy mode; Jetpack Compose; offline Indic TTS (Piper/IndicTTS); remote config via signed QR/JSON.

**Builds on or contributes to:**

- Fossify Launcher / Simple Launcher
- Lawnchair
- Piper TTS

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

This project is at the research and design stage. The problem statements were researched with AI-assisted web research; unsourced entries and verdicts about existing tools are researcher judgement and may be wrong. It is not a medical device or an emergency service, and nothing here should be relied on for health or safety until it has been tested with real users and qualified professionals. Product names mentioned belong to their owners. Full disclaimer: [ABOUT.md](ABOUT.md#disclaimer-these-projects-belong-to-everyone).

## Licence

[MIT](LICENSE). Free for everyone, forever.
