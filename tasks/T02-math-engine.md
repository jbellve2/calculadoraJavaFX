# T02 — Math engine (CalculatorEngine) + unit tests

**Status:** backlog · **Depends on:** T01

## Goal

Implement the pure-Java calculator core: the arithmetic state machine, its display
snapshot and its display modes, with no JavaFX imports and full JUnit 5 coverage.

## What to build

- `calculator.domain.DisplayMode` — enum `NORMAL`, `RATE_SET`, `ERROR`.
- `calculator.domain.CalcResult` — immutable snapshot: display string (thousands
  separator, max 8 digits), `DisplayMode`, active operator character (or none), and
  flags `memoryActive`, `memoryNegative`, `euroMode`, `localMode`, `rateSet`, `error`.
- `calculator.domain.CalculatorEngine` — state machine receiving high-level intents
  (`digit(char)`, `dot()`, `operator(op)`, `equals()`, `percent()`, `sign()`, `back()`,
  `clearEntry()`, `clearAll()`, `doubleZero()`) and returning a `CalcResult`.
  - Entry buffer: max 8 digits + sign + decimal point.
  - Immediate-execution chaining (`2+3+` evaluates `5` at the second `+`).
  - Last-operation register: repeated `=` repeats the last operation (`5+2==` → `9`).
  - `BigDecimal` with `MathContext(10, HALF_UP)`; more than 8 significant digits → `E`.
  - Percent (real Casio behaviour): with `×`/`÷`, `A×B%` = `A×B/100`; with `+`/`-`,
    `A±B%` = `A±A·B/100`.
  - `E` error state locks every key except `AC`/`C`.
- `src/test/java/calculator/domain/CalculatorEngineTest.java` — one test per
  edge-case rule in `PLAN.md` (section "State machine and edge cases"), plus at least:
  `2+3+=` → `5`; `5×2==` → `20`; `99999999×99999999` → `E`; `5/0` → `E`;
  `0.1+0.2` → `0.3`; `0` then `00` → `0`; `123.45` with `%` under `+` and under `×`;
  `+/-` on entry and on result; backspace to `0`; `C` keeps pending operator;
  `AC` resets everything.

## Acceptance criteria

- [ ] `calculator.domain` has **zero** `javafx.*` imports (grep-checked).
- [ ] No lambda expressions and no Stream API in the domain package.
- [ ] `gradlew test` is green with at least 25 assertions across the engine tests.
- [ ] Every edge-case rule of the `PLAN.md` closed spec has a named test.
- [ ] Tests are headless (no `Application`/`Stage`/`Scene` construction).
