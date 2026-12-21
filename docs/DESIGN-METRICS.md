# Design metrics

Sixteen rules, measured by `DesignAudit` in unit tests for every profile, and live on the phone under Design check. Sources with links are in [research/landscape.md](research/landscape.md).

| Rule | Target | Fails below | Basis |
|---|---|---|---|
| Choices on screen | 5 or fewer | more than 7 | W3C COGA 4.6.3 |
| Fits one screen | no scrolling | any scrolling | COGA, keep important things visible |
| Tile height | 88 dp (14 mm) | 48 dp | Leitao and Silva 2012, adults 65 to 95; Android minimum 48 dp |
| Gap between tiles | 12 dp, 24 dp when holding | 8 dp | Our choice; that study found spacing made no difference, so size matters more |
| Tile text | 24 sp | 18 sp | Our choice, above WCAG large text |
| Clock | 56 sp | 40 sp | Our choice: readable across a table |
| Main text contrast | 7:1 | 4.5:1 | WCAG 1.4.6 and 1.4.3 |
| Small text contrast | 4.5:1 | 4.5:1 | WCAG 1.4.3 |
| Graphics contrast | 3:1 | 3:1 | WCAG 1.4.11 |
| Help tile contrast | 4.5:1 | 4.5:1 | WCAG 1.4.3 |
| Voice labels | on, for non-readers | off | COGA |
| Help needs a hold | 2 s | 1 s | COGA, prevent mistakes |
| Repeat taps ignored | 0.5 s, 1 s with tremor | 0.25 s | Our choice |
| Hold length | 0.4 to 1.5 s | 0.25 s, or over 3 s | Our choice |
| Time to tap again | 3 s | 2 s | WCAG 2.2.1 |
| Day in words | on, for memory loss | off | Dementia design guidance |

"Our choice" means we found no firm number and would like evidence. The Simple profile allows six tiles because the carer asked for them; the audit marks it "to improve".

Passing these rules does not mean a person can use the phone. Only watching them does.

# Usage metrics

Counted on the phone, shown to the carer, never sent.

| Metric | Meaning | Goal |
|---|---|---|
| Time to call | Home appearing to a tile chosen | 8 in 10 within a minute |
| Missed touches | Taps on nothing, ignored repeats, short holds, unanswered prompts, out of all touches | under 1 in 10 |
| Calls stopped in time | Stopped on the Calling screen | shows the guard is needed |
| Accidental exits | Left home without choosing a tile | none in two weeks |
| Setup time | First page to finish | under 10 minutes |

**Layout trial.** Layout A one day, B the next, for 14 or 28 days. No winner is named until each has 8 calls on 3 days. It compares two layouts for one person. It is not evidence about anyone else.
