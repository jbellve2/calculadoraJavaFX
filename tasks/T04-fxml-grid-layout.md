# T04 — FXML irregular key-grid layout

**Status:** backlog · **Depends on:** T01

## Goal

Replace the placeholder FXML with the full SceneBuilder-compatible layout of the
calculator face: solar panel, sunken LCD with status indicators, and the irregular
key grid faithful to the Casio MS-80VER II.

## Layout spec (fixed — do not improvise)

- **Top function row** (narrow, ~26 px high, outside the body grid): `OFF` · `+/-` ·
  `%` (RATE SET) · `Local` · `Euro`.
- **Body grid: `GridPane` of 5 columns × 5 rows.** Starting-point arrangement, to
  be checked against a real MS-80VER II photo before coding (see note below):
  memory/edit keys on the left, digits in the middle, operators `÷ × - +` in a
  right-hand column, with `+` twice as tall as the other keys. Exact cell map
  (col, row are 0-based inside the body `GridPane`):
  - Row 0: `MC` (0,0) `MR` (1,0) `M-` (2,0) `M+` (3,0) `▶` (4,0)
  - Row 1: `C` (0,1) `AC` (1,1) `7` (2,1) `8` (3,1) `9` (4,1)
  - Row 2: `=` (0,2) `÷` (1,2) `4` (2,2) `5` (3,2) `6` (4,2)
  - Row 3: `×` (0,3) `-` (1,3) `1` (2,3) `2` (3,3) `+` (4,3, spanning down into row 4)
  - Row 4: `0` (0,4) `00` (1,4) `.` (2,4) `3` (3,4) — the fifth cell of the row is
    taken by the bottom half of the `+` key (col 4).
- **`+` vertical key**: `+` is one button, twice as tall as the others, in col 4
  with `GridPane.rowIndex=3`, `GridPane.rowIndexSpan=2` (its top half beside the
  `2` key, its bottom half beside the `3` and `.` keys). If SceneBuilder
  round-tripping of `rowIndexSpan` proves unreliable, model the right-hand area as
  its own `HBox`/`VBox` column with `+` given double height — the visual result
  (one key twice as tall) is what matters.
- **`=` position**: first cell of row 2 (col 0), as on the real device; `÷` sits to
  its right, then `4 5 6`.
- **LCD area**: one `Label` `fx:id="LCDisplay"` (8 digits, thousands separator) with a
  right-aligned operator `Label` `fx:id="LBOperator"`, and a top row of micro-indicator
  labels (`LBLMemory`, `LBLSign`, `LBLEuro`, `LBLRate`).
- **Solar-panel decoration**: a styled `Region`/`Pane` strip above the LCD (no
  hand-built markup tricks SceneBuilder cannot round-trip).

> If a real MS-80VER II photo contradicts this map, update this task file **before**
> coding (the map is the contract for the reviewer); do not improvise in code.

## Acceptance criteria

- [ ] One FXML file, one screen; the root element declares `fx:controller` pointing at
      `calculator.ui.CalculatorController`.
- [ ] The file opens and saves cleanly in SceneBuilder (standard JavaFX controls and
      layouts only; no custom nodes, no absolute `AnchorPane` pixel hacks that break
      resizing).
- [ ] Every bound control has an `fx:id` with the correct type prefix (`BT` button,
      `LB` label, `HB`/`VB`/`GN` containers…) and a matching `@FXML` field name in the
      controller (or is reserved for T05/T06 styling if it needs no controller field).
- [ ] Every key button wires its action through `onAction="#methodName"` (no `onAction`
      left empty on a functional key; no lambdas).
- [ ] The `+` key is visibly twice as tall as the other keys and the layout survives
      window resize without clipping keys.
- [ ] Tab traversal order is logical: memory/edit row first, then each body row
      left-to-right (digits before their row's operators), `=` reachable right after
      the `+`/`-` keys.
- [ ] No inline `style="-…"` attributes anywhere in the FXML (styling is T05's job,
      through `styleClass` only).
