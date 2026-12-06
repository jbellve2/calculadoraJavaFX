# T06 — Controller wiring + physical keyboard

**Status:** backlog · **Depends on:** T02, T03, T04, T05

## Goal

Connect the finished layout to the finished domain: every key (mouse and physical
keyboard) drives the `CalculatorEngine` / `MemoryRegister` / `CurrencyConverter` and
repaints the LCD and the indicator labels. The controller must contain **zero**
arithmetic or state logic.

## What to build

- `src/main/java/calculator/ui/CalculatorController.java` (package `calculator.ui`):
  - the three IntelliJ folding sections, in order: `FXML COMPONENTS` (all `@FXML`
    fields matching the FXML `fx:id`s), `GLOBAL VARIABLES` (the `CalculatorEngine`,
    `MemoryRegister`, `CurrencyConverter` instances and any constants), `METHODS`
    (event handlers first, then public helpers, then private helpers);
  - one `@FXML` handler per key (or one shared `onKey` reading the button's `id`/
    `userData`) that translates the click into a domain intent and repaints from the
    returned `CalcResult`: display text, operator marker, `M`/`-`/`Euro`/`Rate`
    indicators, `E` error state;
  - physical keyboard support installed on the root/scene (`setOnKeyPressed` with a
    `switch`/`if` over `KeyCode` — **no lambdas**): digits `0-9`, numpad digits,
    `+ - * /`, `Enter`/`=` → `=`, `Backspace` → `▶`, `Escape` → `AC`, `.` and `,` →
    decimal point, `c` → `C`.
- Keymap table (document it at the top of the controller and in the task report):
  physical key → virtual key → engine intent, so the reviewer can verify both paths
  produce identical results.
- If any domain gap appears while wiring (e.g. an intent the engine cannot express),
  fix the domain class and add its unit test in the same task.

## Acceptance criteria

- [ ] Every functional key in the FXML performs its documented behaviour end-to-end
      (click → engine → repaint), including `+/-`, `%`, `Local`, `Euro`, RATE SET,
      `MC/MR/M-/M+`, `▶`, `C`, `AC`, `00`, `.`.
- [ ] Every physical key in the keymap table behaves exactly like its virtual twin
      (verified manually by the human against the table).
- [ ] The controller contains no arithmetic, no number formatting and no state
      transitions: all of it lives in `calculator.domain` (reviewer greps for
      `BigDecimal`, `+`/`-` on doubles, and `if`-chains over display states).
- [ ] No lambda expressions (`->`) anywhere; keyboard handling uses a named method.
- [ ] The controller keeps the three `editor-fold` sections with nothing outside them,
      and every `fx:id` in the FXML has its matching `@FXML` field.
- [ ] `gradlew test` is green (all tests, not only new ones); any domain change made
      while wiring ships with a new unit test.
