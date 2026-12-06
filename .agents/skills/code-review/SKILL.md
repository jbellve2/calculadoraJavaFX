---
name: code-review
description: Reviews changes made to this app (JavaFX desktop code: FXML, CSS and Java). Use when reviewing changed files for a task, verifying its acceptance criteria, or checking that nothing previously working broke.
---

# Code review

Review only the files changed by the task under review. Prefer small, targeted fixes over large refactors: when something is imperfect but works and is out of scope, say nothing rather than suggest a rewrite.

## Checklist (in this order)

1. **Acceptance criteria.** Read the task file in `tasks/` and check every acceptance criterion against the diff. A criterion passes only with concrete evidence (file and line, or a test result). A feature that only exists in tests but is not visible on screen does not pass.
2. **No regressions.** Confirm that what already worked still works: callers of changed methods, shared domain classes, and the full `gradlew test` run, not only the new tests.
3. **SceneBuilder compatibility.** Every changed or new `.fxml` file still opens and saves in SceneBuilder: standard JavaFX controls and layouts (or a library already in `build.gradle.kts`), `fx:controller` on the root, an `fx:id` + `@FXML` pair for every bound control — with the `fx:id` named by the prefix convention (control-type prefix + PascalCase name, e.g. `TFNom`, `LBMostraDades`) — and no fixed `layoutX/Y` positioning outside a single fixed-size dialog.
4. **Code sections.** Every changed controller keeps the three IntelliJ folding-tag sections in order — `//<editor-fold desc="FXML COMPONENTS">`, `desc="GLOBAL VARIABLES"`, `desc="METHODS"`, each closed with `//</editor-fold>` — with no field or method outside them and nothing misplaced (a bound control outside `FXML COMPONENTS`, or a helper method in the wrong section, is a defect). Sources must stay at the Java 11 language level unless `PLAN.md` raises it, and no lambda expression (`->`) may appear in Java code (handlers belong in FXML `onAction="#method"` attributes; loops replace Stream-API chains).
5. **Classpath, not module path.** No `module-info.java` may appear (the project stays on the classpath, with JavaFX supplied as Gradle-plugin dependencies); one appearing is a defect.
6. **Domain logic stays out of controllers.** Calculations, validation and file or database access live in plain Java classes free of `javafx.*` imports, with unit tests in `src/test/java/`. A controller that computes business rules inline, or domain logic that needs a display to be tested, is a defect.
7. **Data flows through the persistence layer.** Screens read and save data only through the persistence classes (and, through them, the files under `data/`). Any data written into the UI code (hard-coded lists, mock arrays, literals that belong in the data file) is a defect. Persistence re-reads the file on every request and writes atomically (temp file + rename); a half-written file or an in-memory copy that can go stale is a defect.
8. **Design rules.** The screen follows the `project-design` skill: real layout containers, styles only in `src/main/resources/styles/` (every screen loads a stylesheet by default — an unstyled form or an inline `style="-…"` attribute is a defect), badges with text plus color, labels on form controls, compact tables, keyboard traversal and default/cancel buttons.
9. **Tests.** Unit tests use JUnit 5 (`org.junit.jupiter`) and test the domain package directly. No test needs a display, and no test may modify the real files under `data/` (a test that needs data copies it to a temporary directory first).
10. **Simple, readable code.** Clear names, no dead code, no `System.out.println` left behind, no speculative abstractions.
11. **Portability (Linux first, Windows second).** Paths are built with `Path`/`Paths.get` and `File.separator` — a drive letter, a literal backslash or a `cmd`/PowerShell-only command is a defect, because the same code and tests must run on Linux. Text files keep LF endings (`.gitattributes` normalises them) and the `gradlew` launcher keeps its executable bit, so `./gradlew test` still works there.

## Reporting

- Report each finding as: file and line, what is wrong, why it matters, and the smallest fix that would resolve it.
- Do not propose changes unrelated to the task or to a concrete defect.
- End with an explicit verdict: PASS when `gradlew test` is green (paste its output in the report), every criterion passes and nothing previously working broke; FAIL otherwise.
