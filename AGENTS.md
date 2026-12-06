# AGENTS.md — OpenCode harness for this repository

This file documents the OpenCode harness: how tasks are tracked, which agents and skills exist, where the code lives and how changes are validated. It is a **generic environment for building JavaFX desktop projects**. Each project built here is a Gradle + JavaFX project opened with IntelliJ IDEA (Community or Ultimate). The language level is **Java 11** unless a project's `PLAN.md` raises it (the JDK may be newer, e.g. 21, but sources stay Java 11: no `var`, records or other post-11 syntax unless the plan says so).

## Task workflow

The task workflow described in this section runs **only** when the user runs the `/next-task` command or explicitly asks to continue task-driven development. For ordinary prompts — greetings, questions, debugging help, one-off fixes — answer normally and do **not** touch the `## Tasks` section of `PLAN.md`.

- Tasks are Markdown files in `tasks/`, one file per task, with its acceptance criteria.
- The `## Tasks` section of `PLAN.md` is the single source of truth for task order and status. Statuses: `N:[backlog]`, `N:[ready]`, `N:[in progress]`, `N:[in review]` and `N:[done]`.
- `/next-task` (defined in `.agents/commands/next-task.md`) picks the highest-priority `[ready]` task (lowest N), implements that one task only, validates its acceptance criteria, marks it `[done]` only when every criterion passes and `gradlew test` is green, and makes one commit (`TXX: <title>`). One task per run; never start a second one.
- Commits stay **local**: no agent runs `git push`. Pushing needs the user's explicit approval (`opencode.json` keeps `git push*` on `ask`) and, once branch protection is enabled on GitHub, a pull request. See `README.md` (*Blindar la plantilla*) for how to re-enable pushing.

## JavaFX project rules (fixed)

These rules apply to every JavaFX project created with this environment:

1. **SceneBuilder compatibility.** Every `.fxml` file must stay openable and editable in SceneBuilder:
   - one FXML file per screen/dialog, loaded through `FXMLLoader` with a matching controller;
   - the root element declares `fx:controller` pointing at the controller class;
   - every bound control uses `fx:id` **and** a matching `@FXML` field in the controller (never `findViewById`-style lookups);
   - only standard JavaFX controls and layouts (or libraries already declared in `build.gradle.kts`); no hand-built markup tricks that SceneBuilder cannot round-trip.
2. **`fx:id` naming.** Every `fx:id` used by a controller starts with the control type's prefix, immediately followed by the PascalCase name: `TFNom`, `TFCognom`, `LBMostraDades`. The `@FXML` field keeps the same name. Prefixes: `TF` TextField, `PF` PasswordField, `TA` TextArea, `LB` Label, `BT` Button, `CB` ComboBox, `CK` CheckBox, `RD` RadioButton, `TV` TableView, `LV` ListView, `DP` DatePicker, `SP` Spinner, `SPM` ScrollPane, `SPN` SplitPane, `HB` HBox, `VB` VBox, `GN` GridPane, `BN` BorderPane, `AN` AnchorPane, `FN` FlowPane.
3. **Code sections (IntelliJ folding).** Every section of a class is wrapped in IntelliJ IDEA folding tags, so the sections are real collapsible regions in the IDE, not just comments. A controller class has exactly three sections, in this order, each opened with `//<editor-fold desc="…">` and closed with `//</editor-fold>`:
   - `//<editor-fold desc="FXML COMPONENTS">` — the `@FXML`-annotated fields bound to the FXML file (`fx:id` references);
   - `//<editor-fold desc="GLOBAL VARIABLES">` — all `static` global variables used by the project (constants, shared state);
   - `//<editor-fold desc="METHODS">` — every other method: `@FXML` event handlers first, then public helpers, then private helpers.
   No fields or methods outside these three sections. Other classes with clearly separated parts (for example a persistence class with parsing, validation and file access) may use the same `//<editor-fold desc="…">` / `//</editor-fold>` wrapping with section names that fit their role.
4. **Domain logic stays out of controllers.** Pure business logic (calculations, validation, persistence) lives in plain Java classes in their own package, free of JavaFX imports, so it can be unit-tested without a display.
5. **Classpath, not module path.** No project creates a `module-info.java`: sources compile and run on the classpath (unnamed module) and JavaFX comes from the `org.openjfx.javafxplugin` plugin as dependencies. This keeps non-modular third-party libraries usable and avoids `--add-opens`/`--add-exports` clutter in code and tests.
6. **No lambda expressions.** Java code contains no lambda expressions (`->`): event handlers are wired in FXML through `onAction="#methodName"` attributes pointing at named controller methods, and loops are used instead of Stream-API chains (which would need lambdas).
7. **CSS by default.** Every screen/form loads a stylesheet from `src/main/resources/styles/` by default (through the scene or root node `stylesheets` property); inline `style="-…"` attributes and scattered `setStyle` calls are not used.
8. **Linux first, Windows second.** Code, tests and scripts must run on Linux (the usual machine) as well as on Windows: paths are built with `Path`/`Paths.get` and `File.separator` (never drive letters or literal backslashes), file access goes through `Path`/`Files` rather than OS-specific shell calls, text files keep LF endings (`.gitattributes` at the repo root normalises them) and the `gradlew` script is committed with its executable bit so `./gradlew test` works on Linux.

## Agents

Defined in `.agents/agents/` (`.opencode/` is only a link to `.agents/` — a junction on Windows, a symlink on Linux — and may be missing altogether; always write to `.agents/`).

- **orchestrator** (primary) — coordinates one task at a time: picks the first `[ready]` task in `PLAN.md`, delegates implementation to the programmer and validation to the reviewer, and marks the task done only when every acceptance criterion passes and `gradlew test` is green. It writes no code: the only file it edits is `PLAN.md`, and only its `## Tasks` section. It makes the commit itself.
- **programmer** (subagent) — implements exactly one task with small, focused changes and reports the files it changed. Keeps domain logic in plain Java classes, separate from controllers and FXML. Never edits `PLAN.md` or `tasks/`.
- **reviewer** (subagent) — reviews the files changed by one task, checks every acceptance criterion, runs `gradlew test` (all tests, not only the new ones) and pastes its output in the report, and checks for regressions and basic accessibility. Never edits files and never launches the app. Ends with a `PASS` or `FAIL` verdict.

## Skills

Defined in `.agents/skills/`.

- **project-design** — design rules for JavaFX screens (FXML structure, layout choice, tables, spacing, focus traversal, accessibility) so screens look like a finished product. The programmer loads it when a task involves FXML or CSS.
- **code-review** — the review checklist the reviewer follows, in order: acceptance criteria, no regressions, SceneBuilder compatibility, controller sections, domain logic separation, tests, simplicity.

## Project structure

- `settings.gradle.kts` / `build.gradle.kts` (repo root, Kotlin DSL) — Gradle build: Java 11 language level (the JDK may be newer, e.g. 21), JavaFX via the `org.openjfx.javafxplugin` plugin, `application` plugin for `gradlew run`, JUnit 5 for tests. The Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/`) is committed so the project builds without a system Gradle: `gradlew` keeps its executable bit and LF line endings (`.gitattributes` at the repo root enforces them), otherwise `./gradlew test` fails on Linux.
- `src/main/java/` — Java sources, in packages: the `Main` class that loads the first FXML, one controller per FXML file, and a `domain` (or similar) package with the pure logic.
- `src/main/resources/fxml/` — the `.fxml` files, one per screen, SceneBuilder-compatible.
- `src/main/resources/styles/` — the `.css` files applied through the scene or root node `stylesheets` property; every screen loads a stylesheet by default (CSS is on by default, not an afterthought).
- `src/test/java/` — JUnit 5 unit tests for the domain package (JavaFX-independent code only).
- `data/` — optional data files (e.g. JSON) read and written only through the persistence classes, never embedded in code.
- `tasks/` — one Markdown file per task, with its acceptance criteria.

## Validation

- `gradlew test` (or `gradle test` if the wrapper is missing) is the gate for every task: a task is `[done]` only when the full test suite is green and every acceptance criterion passes. On Linux the wrapper is called as `./gradlew test` (or `.\gradlew.bat test` on Windows) — the same command is used from a shell and from IntelliJ, so no task depends on one OS.
- The programmer and the reviewer run `gradlew test` after each change; nobody runs `gradlew run` (the GUI never opens in an automated run).
- Unit tests live in `src/test/java/` (`JUnit 5`, `org.junit.jupiter`). They test the domain package directly; no test may need a display or touch real `data/` files.
- No test may modify the real files under `data/`.

## Language

- The harness itself (agents, commands, skills and this AGENTS.md), all code and comments — including the three controller section headers — and all file and class names, `PLAN.md`, the task files and commit messages are always written in **English**, even when the user writes in Catalan.
- The only Catalan content is the text the user sees on screen (UI copy, labels, messages) and `README.md`.
- Answers to the user are written in the user's own language.
