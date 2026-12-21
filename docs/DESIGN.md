# Design

The look comes from a travel-app concept: soft grey canvas, peach gradient, ink badges, big light numbers with small units, a route with numbered stops. We kept what helps and changed what does not.

| From the reference | Here | Changed because |
|---|---|---|
| Peach gradient card | The sky: peach morning, blue afternoon, coral evening, indigo night | Colour now carries meaning |
| Map route with stops | The day plan: done, now, next | A day is easier to follow as a path |
| Highlighted bar, pie, person pictograms | Carer insights only | The person never sees numbers about themselves |
| Green #10A86E | #0E9762 | The original is 2.9:1 on white; graphics need 3:1 |
| Urbanist everywhere | Atkinson Hyperlegible for low vision | It keeps I, l, 1 and 0, O apart |
| Tab bar, icon buttons, search | Removed | Every extra control is a way to get lost |

## Rules we hold to

- **Faces, not icons.** The fade behind a name never covers the face. Without a photo, a first letter, not a grey silhouette.
- **Help never moves, dims or scrolls.** Same corner, same red, in every state.
- **Nothing moves by itself.** Movement only answers a touch or shows a call in progress.
- **Be honest.** Say "Text to Priya did not go" rather than imply it did.
- **"Hello" at night, not "Good night".** Someone awake at 2 am needs to know it is night, not be sent away.
- **The person's text size is ours to get right**, so home ignores the system font setting it already exceeds. Carer screens follow it.
- **Calm, not childish.** No cartoons, badges or rewards.

Colours live in `core/design/Palette.kt`, sizes in `core/profile/Profiles.kt`. Change them there and the tests tell you if a rule breaks.
