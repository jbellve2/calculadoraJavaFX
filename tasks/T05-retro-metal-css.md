# T05 — Retro-metal CSS (case, LCD, keys)

**Status:** backlog · **Depends on:** T04

## Goal

Style the calculator so it reads as a finished product, not a prototype: blue metallic
case with 3D volume, sunken green-grey LCD with 7-segment digits, and navy-blue keys
with a believable pressed state.

## What to build

- `src/main/resources/styles/calculator.css` (extended or split into `case.css` +
  `keys.css` if it grows too big — still loaded through the scene/root `stylesheets`
  property):
  - **Case**: blue metallic finish via `linear-gradient` (light centre band, darker
    edges), rounded corners (`-fx-background-radius`), inner + outer `dropshadow`
    effects on the case border for the 3D volume, and the solar-panel strip styled as
    a dark glossy rectangle with a subtle diagonal shine.
  - **LCD**: green-grey background (≈ `#b8c4a8`), inset/sunken border (dark top-left
    inner shadow + light bottom-right highlight), digits in `DSEG7 Classic` (fallback:
    the closest monospaced family if the font failed to load in T01), right-aligned
    text, and the micro-indicators (`M`, `-`, `Euro`, `Rate`) and the right operator
    marker in a small dark type on the LCD background.
  - **Keys**: navy-blue rounded keys with a top-to-bottom gradient (light top, dark
    bottom) and a bottom border/shadow that fakes key relief; `:pressed` inverts the
    relief (inset shadow + darker gradient + 1 px translate down) so a press reads as
    a physical key travel. `C`/`AC` use the same relief in orange. The `+` key keeps
    its double height and gets the same navy treatment.
  - Focus: a visible `:focused` ring on keys (accessibility).
- Apply `styleClass` values in the FXML where needed (classes only — no inline
  `style="-…"`).

## Acceptance criteria

- [ ] No inline `style="-…"` attributes in any FXML and no `setStyle(...)` calls in
      any Java file: every visual rule lives in a stylesheet under
      `src/main/resources/styles/`.
- [ ] The stylesheet is attached through the scene or root node `stylesheets` property.
- [ ] Visual checklist (human screenshot review, compared against a real MS-80VER II
      photo): blue gradient case with visible inner+outer border shadow; sunken
      green-grey LCD; 7-segment (or fallback monospaced) digits; top indicators
      `M - Euro Rate` legible on the LCD; active-operator marker on the right; every
      key visibly sinks when pressed; `C`/`AC` orange.
- [ ] LCD text/background contrast stays readable (≈4.5:1 minimum for the digits).
- [ ] `gradlew test` is still green (CSS-only task: no test may break).
