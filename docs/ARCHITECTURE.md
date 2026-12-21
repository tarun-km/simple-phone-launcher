# Architecture

```
:core  plain Kotlin, no Android              :app  Jetpack Compose
  profile/   Preset + SupportNeeds -> UiSpec    ui/home/    what the person sees
  design/    Palette, HomeLayoutSolver,         ui/carer/   everything behind the PIN
             DesignAudit                        ui/setup/   first-run wizard
  config/    HomeConfig, rules, setup links     data/       config, events, PIN, photos, voice
  metrics/   events, Insights, LayoutTrial      platform/   calls, SMS, location, speech, kiosk
  security/  PIN hashing and lockout
  sos/ time/ message text, day phases
```

**One value drives the screen.** `HomeConfig` (what the carer chose) resolves to a `UiSpec` (every size, count and timing). The app draws exactly that, `DesignAudit` checks exactly that, and the carer's previews are the same composable at a smaller scale. They cannot drift apart.

**Order of decisions:** preset, then added needs, then the carer's fine tuning, then today's trial layout.

**Fitting the screen.** `HomeLayoutSolver` gives up decoration first (the day route becomes a line, then goes), then shrinks the today card, then tiles down to 72 dp. Tests cover five profiles, four combinations of need, ten screens, with and without a plan, in short and tall scripts. Help is never dropped and always last.

**Touch.** One gesture engine handles tap, hear-then-tap and hold. It also counts slips: taps on nothing, ignored repeats, holds let go early.

**Data.** Everything is in private storage: `config.json` (with a backup copy), `events.csv`, photos and recordings. There is no internet permission. Events hold a tile id and a time, never a number or a name.

**Leaving home.** Three levels: default home app; Back ignored and bars hidden; optional device-owner lock task. An exit counts as accidental only if no tile was opened, the screen is on and no call is active.

**SOS.** Location gets five seconds, then texts go out and the call starts without waiting for them. Each text waits for the network's own confirmation. A location older than five minutes is labelled with its age.

**Setup links.** `easyhome://setup?v=1&d=...&h=...` is deflated JSON plus a checksum. Input is size-limited, file names are stripped to plain characters, and a phone with a PIN asks for it first.

## Screenshots

`docs/demo/` draws the illustrated family (`make-demo-art.mjs`), renders it, and writes demo settings (`seed.py`). Debug builds accept `--es section INSIGHTS` on the launch intent to open a carer page directly; release builds ignore it.
