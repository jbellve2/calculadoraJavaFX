# T03 — Memory register + currency converter + persistence

**Status:** backlog · **Depends on:** T02

## Goal

Add the independent memory, the Local/Euro currency conversion with a configurable
rate, and the JSON persistence of the settings — all still pure Java, tested headless.

## What to build

- `calculator.domain.MemoryRegister` — MC/MR/M-/M+ over a `BigDecimal` value:
  - `M+`/`M-` add/subtract the current value into memory; `MR` recalls it; `MC` clears it.
  - Tracks the `M` indicator flag and the memory sign (negative memory lights the
    `M-` micro-indicator, as on the real device).
  - `AC` must NOT clear memory: `clearAll()` on the engine leaves `MemoryRegister`
    untouched; only `MC` does.
- `calculator.domain.CurrencyConverter` — modes `LOCAL` and `EURO` with a configurable
  rate (4 decimals):
  - `Local`/`Euro` convert the displayed value with the active rate (round `HALF_UP`).
  - RATE SET mode edits the rate; while in RATE SET the `%` key doubles as the rate
    editor entry (dual function, as on the real device).
  - With rate 0 or unset, conversion keys are ignored (no error state).
- `calculator.domain.SettingsRepository` — the only class allowed to read/write
  `data/settings.json` (`{ "rate": 161.386, "mode": "EURO" }`):
  - paths built with `Path`/`Paths.get` and `File.separator` (no drive letters, no
    literal backslashes);
  - missing or corrupt file → defaults (mode `LOCAL`, rate unset), never an exception.
- Wire the new intents into `CalculatorEngine` so the domain stays the single source
  of truth for what the display shows (the controller only renders `CalcResult`).
- Tests: `MemoryRegisterTest`, `CurrencyConverterTest` (+ a `SettingsRepositoryTest`
  if time allows) in `src/test/java/calculator/domain/`.

## Acceptance criteria

- [ ] `gradlew test` is green; memory and conversion tests cover at least:
      memory keeps its sign across operations, `AC` does not clear M, `MR` after
      `M-` shows the negative value, round-trip conversion `EURO → LOCAL → EURO` at
      rate `161.386` returns the original amount (within rounding), conversion with
      rate 0 is ignored.
- [ ] No test touches the real `data/` files: persistence tests copy `settings.json`
      into a temp directory (`@TempDir`) and work on the copy.
- [ ] `calculator.domain` still has zero `javafx.*` imports and no lambdas.
- [ ] `SettingsRepository` builds every path with `Path`/`Paths.get` (no OS-specific
      separators hardcoded).
