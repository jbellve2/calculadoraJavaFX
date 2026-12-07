# JavaFX Project — Build Plan: Desktop Calculator (Casio MS-80VER II style)

> This file is the single source of truth for this JavaFX project.
> It keeps the fixed JavaFX rules unchanged and adds the concrete plan: goal, folder
> structure, data model, features and the `## Tasks` task tracker used by `/next-task`.

## Fixed rules (never removed from a project's plan)

- Every `.fxml` file stays SceneBuilder-compatible: one file per screen/dialog, `fx:controller` on the root, `fx:id` + `@FXML` pair for every bound control, standard JavaFX controls and layouts only.
- Every `fx:id` used by a controller is named with the control-type prefix + PascalCase name (`TFNom`, `LBMostraDades`), same name on the `@FXML` field.
- The language level is Java 11 unless this plan raises it: the JDK may be newer (e.g. 21), but sources stay Java 11 (no `var`, records or other post-11 syntax).
- Every controller class is organised in three IntelliJ folding-tag sections, in this order: `//<editor-fold desc="FXML COMPONENTS">`, `desc="GLOBAL VARIABLES"`, `desc="METHODS"`, each closed with `//</editor-fold>`. Nothing lives outside them.
- Pure business logic lives in plain Java classes (a `domain` package) free of `javafx.*` imports, unit-tested in `src/test/java/` with JUnit 5 without a display.
- The project builds and tests with the Gradle wrapper: `gradlew test` is the gate for every task; `gradlew run` starts the app.
- The project compiles and runs on the **classpath**, never the module path: no `module-info.java` is created and JavaFX comes from the `org.openjfx.javafxplugin` plugin as dependencies.
- No lambda expressions (`->`) in Java code: event handlers are wired in FXML through `onAction="#methodName"` attributes pointing at named controller methods, and loops are used instead of Stream-API chains.
- The project runs on **Linux first** (then Windows): paths are built with `Path`/`Paths.get` and `File.separator` (no drive letters, no literal backslashes), text files keep LF endings through the `.gitattributes` at the repo root, and `gradlew` keeps its executable bit so `./gradlew test` works on Linux.
- Every screen/form loads a stylesheet from `src/main/resources/styles/` by default (through the scene or root node `stylesheets` property); no inline `style="-…"` attributes or scattered `setStyle` calls.

## Project

A desktop calculator that imitates the classic Casio MS-80VER II desk calculator: blue metallic case, green-grey 8-digit LCD with top status indicators (`M`, `-`, `Euro`, `Rate`) and a right-side active-operator marker, and physical-looking keys. Full four-function arithmetic with immediate-execution chaining, percent, sign change, independent memory (MC/MR/M-/M+), configurable currency conversion (Local / Euro / RATE SET), double zero, backspace and a clear distinction between `C` (clear entry) and `AC` (all clear). Mouse and physical keyboard are fully supported.

**Closed technology decisions (owner-approved):**

| Decision | Choice | Rationale |
| --- | --- | --- |
| Language level | **Java 11 (source level) on JDK 21** | Fixed template rule: no `var`, no records, no post-11 syntax. |
| UI toolkit | **JavaFX 21** via `org.openjfx.javafxplugin` | Template rule; classpath (no `module-info.java`). |
| Build | **Gradle, Kotlin DSL**, Gradle wrapper 8.14 | Template rule; `gradlew test` is the gate for every task. |
| Pattern | **Strict MVC**: Model = plain `domain` package (zero `javafx.*` imports), View = FXML + CSS, Controller = thin bridge | MVVM would force `javafx.beans` into the ViewModel, breaking the domain-separation rule. |
| 7-segment font | **DSEG7 Classic** (free license) in `src/main/resources/fonts/`, loaded with `Font.loadFont(...)` in `Main` and used through `fontFamily` in CSS | JavaFX CSS does not support `@font-face`. Fallback (decided in T05): monospaced digits on the LCD background if the font cannot be shipped. |

**Closed design decisions (owner-approved):**

- The key grid is **faithful to the real MS-80VER II**: narrow top function row, then a 5-column body with memory/edit keys on the left, digits in the middle and operators on the right (exact cell map in `tasks/T04-fxml-grid-layout.md`).
- `%` uses the **real Casio behaviour**: with `×`/`÷` it is a relative percent (`A×B%` = `A×B/100`); with `+`/`-` it computes `A±A·B/100`.

## Folder structure

```
/                                        ← repo root (one Gradle project)
├── .gitattributes                       ← LF endings + binary markers (already present)
├── AGENTS.md                            ← harness rules (already present)
├── PLAN.md                              ← this file
├── README.md                            ← template docs (already present)
├── settings.gradle.kts
├── build.gradle.kts                     ← Java 11 source level, JavaFX 21, JUnit 5
├── gradle/wrapper/…                     ← Gradle wrapper 8.14 (gradlew keeps +x bit, LF endings)
├── src/main/java/calculator/
│   ├── Main.java                        ← launcher: loads FXML, scene, CSS, font
│   ├── ui/
│   │   └── CalculatorController.java    ← the ONLY controller (FXML ↔ domain bridge)
│   └── domain/                          ← pure logic, ZERO javafx.* imports
│       ├── CalcResult.java              ← immutable snapshot: display text + indicator flags
│       ├── DisplayMode.java             ← enum: NORMAL, RATE_SET, ERROR
│       ├── CalculatorEngine.java        ← arithmetic state machine (the core)
│       ├── MemoryRegister.java          ← M register (MC/MR/M-/M+), M and M- indicators
│       ├── CurrencyConverter.java       ← LOCAL/EURO modes + configurable rate (RATE SET)
│       └── SettingsRepository.java      ← reads/writes data/settings.json (Path/Files only)
├── src/main/resources/
│   ├── fxml/calculator.fxml             ← ONE screen, fx:controller on the root
│   ├── styles/calculator.css            ← blue metallic case, LCD, keys
│   └── fonts/DSEG7Classic-Bold.ttf      ← 7-segment font (free license)
├── src/test/java/calculator/domain/     ← JUnit 5, headless, no display needed
│   ├── CalculatorEngineTest.java
│   ├── MemoryRegisterTest.java
│   └── CurrencyConverterTest.java
├── data/
│   └── settings.json                    ← active rate + currency mode, via SettingsRepository only
└── tasks/
    ├── T01-project-skeleton.md
    ├── T02-math-engine.md
    ├── T03-memory-currency.md
    ├── T04-fxml-grid-layout.md
    ├── T05-retro-metal-css.md
    └── T06-controller-keyboard.md
```

## Architecture (component responsibilities)

### Model layer — `calculator.domain` (plain Java, unit-testable without a display)

1. **`CalculatorEngine`** — the core state machine. Receives high-level intents (`digit(char)`, `dot()`, `operator(op)`, `equals()`, `percent()`, `sign()`, `back()`, `clearEntry()`, `clearAll()`, `doubleZero()`, memory and conversion intents) and returns a `CalcResult`. Owns: the entry buffer (max 8 digits + sign + decimal point), the pending-operator state, the last-operation register (repeat with `=`) and the `E` error state (overflow > 8 significant digits, division by zero). Arithmetic uses `BigDecimal` with `MathContext(10, HALF_UP)`.
2. **`MemoryRegister`** — MC/MR/M-/M+; stores the memory value, the `M` indicator flag and the memory sign. `AC` does NOT clear memory; only `MC` does.
3. **`CurrencyConverter`** — LOCAL and EURO modes; converts the displayed value with the active rate (4 decimals); RATE SET mode edits the rate. If the rate is 0 or unset, conversion keys are ignored (no error).
4. **`CalcResult`** — immutable snapshot the controller reads to paint the screen: display string (thousands separator, max 8 digits), `DisplayMode`, active operator character, and flags `memoryActive`, `memoryNegative`, `euroMode`, `localMode`, `rateSet`, `error`.
5. **`SettingsRepository`** — the only class allowed to read/write `data/settings.json`; paths built with `Path`/`Paths.get` only.

### View layer — resources

6. **`calculator.fxml`** — one file, SceneBuilder-compatible: root `BorderPane` (or `VBox`) with a style class; top `HBox` of micro-indicator labels (`LBLMemory`, `LBLSign`, `LBLEuro`, `LBLRate`); the LCD `Label` `fx:id="LCDisplay"` plus a right-aligned operator `Label` `fx:id="LBOperator"`; solar-panel decoration as a styled `Region`; the key grid in `GridPane`/`HBox` rows. Every bound control has `fx:id` + matching `@FXML` field; every button uses `onAction="#onKey"` or a named method (no lambdas).
7. **`calculator.css`** — all visual finish: linear gradients for the blue metallic case, inner/outer `dropshadow` for 3D volume, sunken green-grey LCD (≈`#b8c4a8`) with inset border, navy-blue rounded keys with a `:pressed` state that inverts the relief, orange `C`/`AC` keys. No inline `style="-…"` and no `setStyle` calls anywhere.

### Controller layer

8. **`Main.java`** — loads the FXML, builds the `Scene`, attaches the stylesheet and loads the DSEG7 font (`Font.loadFont`), fixes title and non-resizable size.
9. **`CalculatorController`** — **zero math**: every key delegates to `CalculatorEngine` / `MemoryRegister` / `CurrencyConverter` and repaints the LCD and indicator labels from the returned `CalcResult`. Physical keyboard handled through `Scene.setOnKeyPressed` with a `switch`/`if` over `KeyCode` (no lambdas). Organised in the three IntelliJ folding sections: `FXML COMPONENTS`, `GLOBAL VARIABLES`, `METHODS`.

## State machine and edge cases (closed spec — one unit test each)

### Display states

| State | Screen shows | Exits on |
| --- | --- | --- |
| `ENTRY` (typing a number) | entry buffer; `+/-` toggles its sign | digit, `.` (one point only), operator, `=`, `C`/`AC` |
| `OPERATOR_PENDING` | pending operand; right operator marker (`+ - × ÷`) lights | new digit starts a fresh entry; pressing the operator again replaces it |
| `RESULT` (after `=` or operator) | result; the next digit starts a NEW entry | digit (new entry), operator (chaining), `=` (repeat last op) |
| `RATE_SET` | active rate (4 decimals) + `Rate` indicator; `Local` enters, `Euro` exits | digits, `.`, `+/-` edit the rate; `Local`/`Euro` exit the mode |
| `ERROR` (`E`) | `E` on the right of the screen; everything locked except `AC` (and `C`) | `AC` → clean state; every other key ignored |

### Edge-case rules

1. **Overflow > 8 significant digits** → `ERROR` with `E`; locked until `AC`/`C`. `BigDecimal` `MathContext(10, HALF_UP)` avoids binary-float artifacts (`0.1+0.2` must show `0.3`).
2. **Division by zero** → same `ERROR`/`E` state.
3. **`00` key**: ignored when the entry is `"0"` or empty; otherwise appends two zeros, respecting the 8-digit cap (extra digits truncated, no error).
4. **Decimal point**: ignored if a point already exists; a lone `.` becomes `0.`.
5. **`▶` backspace**: deletes the last digit; with one digit left returns to `0`; ignored in `RESULT` and `ERROR`.
6. **`C`** clears only the current entry (operand and pending operator survive); **`AC`** resets everything (operand, operator, `RATE_SET`, `ERROR`) but **never** the memory register (real-device behaviour; `MC` clears memory).
7. **Chaining**: immediate-execution mode like the real Casio — `2+3+` evaluates `5` at the second `+`. Repeated `=` repeats the last operation (`5+2==` → `9`).
8. **`%`**: with `×`/`÷` it is a relative percent (`A×B%` = `A×B/100`); with `+`/`-` it computes `A±A·B/100`; in `RATE_SET` context the key doubles as the rate editor entry (dual function, as on the real device).
9. **Memory**: `MR` recalls M into the display (as a `RESULT`); `M-` on a negative memory lights the `M-` micro-indicator; `AC` does not clear M.
10. **Conversion**: `Local`/`Euro` convert the displayed value with the active rate; with rate 0/unset the key is ignored (no error).
11. **`+/-`** toggles the sign of the current entry or result only (never of an already-closed operand).

## Data model

- `data/settings.json` (optional, created on first write): `{ "rate": 161.386, "mode": "EURO" }` — the active conversion rate (4 decimals) and the currency mode (`LOCAL` / `EURO`). Read and written **only** through `SettingsRepository`; tests that need it copy it into a temp directory and never touch the real file.

## Features (build order)

1. Gradle + JavaFX skeleton with the 7-segment font and base CSS (T01).
2. Math engine: arithmetic, 8-digit cap, chaining, percent, error states (T02).
3. Memory register + currency converter + settings persistence (T03).
4. FXML layout of the irregular key grid (T04).
5. Retro-metal CSS: case, LCD, key relief and press effects (T05).
6. Controller wiring + physical keyboard support (T06).

## Tasks

<!-- One line per task: `N. [status] TXX — Title — tasks/TXX-file.md (Depends on: TYY)`.
     /next-task reads and writes this section; keep it current. -->

1. [done] T01 — Project skeleton, Gradle build and resources — tasks/T01-project-skeleton.md
2. [done] T02 — Math engine (CalculatorEngine) + unit tests — tasks/T02-math-engine.md (Depends on: T01)
3. [done] T03 — Memory register + currency converter + persistence — tasks/T03-memory-currency.md (Depends on: T02)
   Resolved: the `gradlew test` gate was executed after `*gradlew*` shell permission was granted — full suite green (47/47, BUILD SUCCESSFUL), confirmed twice (programmer fix run + reviewer re-review).
4. [done] T04 — FXML irregular key-grid layout — tasks/T04-fxml-grid-layout.md (Depends on: T01)
   Resolved after the user checked a real MS-80VER II photo: the `3` key sits to the right of `2`, not under it, and `=` belongs beside `0` in the last row. Final layout: row 2 `÷ 4 5 6` (cell (0,2) empty), row 3 `× - 1 2 3` with `+` spanning col 4 rows 3-4, row 4 `= 0 00 .` with `+`'s bottom half in col 4. Full suite green (47/47, BUILD SUCCESSFUL) and reviewer PASS on all criteria. NOTE: `tasks/T04-fxml-grid-layout.md` still shows the old cell map — editing `tasks/` is permission-denied for agents; the file needs a manual edit to match the FXML.
5. [done] T05 — Retro-metal CSS (case, LCD, keys) — tasks/T05-retro-metal-css.md (Depends on: T04)
   Reviewer PASS on all criteria: no inline styles/setStyle, stylesheet attached via scene, LCD contrast ≈9.7:1, `:pressed`/`:focused` states implemented, full suite green (47/47, BUILD SUCCESSFUL).
6. [done] T06 — Controller wiring + physical keyboard — tasks/T06-controller-keyboard.md (Depends on: T02, T03, T04, T05)
   Reviewer PASS on all criteria: every FXML key and every physical key drives the engine → repaint end-to-end; controller has zero arithmetic/formatting/state logic (grep clean for BigDecimal, `->`, `::`, setStyle, var); three editor-fold sections intact with all 40 fx:id↔@FXML pairs matched; FXML stays SceneBuilder-compatible. Full suite green (47/47, BUILD SUCCESSFUL).

## Verification strategy

- **Automated gate (every phase):** the full `gradlew test` suite must be green, not only the new tests — the gate for marking a task `[done]`.
- **T01:** `gradlew test` + one manual `gradlew run` by the human (never by an agent) to confirm the font and CSS load; check `gradlew` has the +x bit and LF endings.
- **T02/T03 (domain):** headless JUnit 5 per domain class; an oracle table for the edge-case spec (e.g. `2+3+=` → `5`; `5×2==` → `20`; `99999999×99999999` → `E`; `5/0` → `E`; `0` then `00` → `0`; percent with `+` and with `×`). Persistence tests use a temp directory, never real `data/` files.
- **T04 (layout):** static checklist — opens in SceneBuilder without errors; every `fx:id` has its `@FXML` twin; the `+` key keeps `rowSpan=2` at any window width; logical tab traversal (memory/edit row first, then each body row left-to-right, `=` reachable right after the `+`/`-` keys).
- **T05 (visual):** screenshot comparison against a checklist — blue gradient case with double inner/outer border shadow, sunken green-grey LCD with 7-segment digits, top indicators `M - Euro Rate`, active-operator marker on the right, `:pressed` state visibly sinks each key.
- **T06 (integration):** a keymap table (physical key → virtual key → engine intent) verified manually, plus domain tests covering the same paths; final `code-review` pass (SceneBuilder compatibility, controller sections, domain separation, LCD text/background contrast and `focusedTraversable` for basic accessibility).
