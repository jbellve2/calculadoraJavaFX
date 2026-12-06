# JavaFX Project — Build Plan (template)

> This file is the single source of truth for one JavaFX project built with this environment.
> When a new project starts, replace this template with its concrete plan: keep the
> `## Tasks` section as the task tracker (statuses `N:[backlog]`, `N:[ready]`, `N:[in progress]`,
> `N:[in review]`, `N:[done]`) and keep the fixed JavaFX rules below unchanged.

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

<replace with the project goal: what the teacher/user can do, in two or three sentences>

## Folder structure

```
/                          ← repo root (one Gradle project)
├── .gitattributes           ← LF line endings + binary markers (the project also runs on Linux)
├── build.gradle.kts       ← Java 11 language level, JavaFX 21 (JavaFX Gradle plugin), JUnit 5
├── settings.gradle.kts
├── gradle/wrapper/…       ← committed Gradle wrapper (`gradlew` keeps its executable bit)
├── src/main/java/         ← Main class, one controller per FXML, domain package
├── src/main/resources/fxml/     ← SceneBuilder-compatible screens
├── src/main/resources/styles/   ← CSS applied through the scene or root node
├── src/test/java/         ← JUnit 5 unit tests for the domain package
├── data/                  ← optional data files, accessed only through persistence classes
└── tasks/                 ← one Markdown file per task, with its acceptance criteria
```

## Data model

<describe the data files or database here: shape, keys, derived values, cascade rules>

## Features (build order)

<numbered list of features, each one later expanded into a task file in tasks/>

## Tasks

<!-- One line per task: `N. [status] TXX — Title — tasks/TXX-file.md (Depends on: TYY)`.
     /next-task reads and writes this section; keep it current. -->

1. [backlog] — no tasks defined yet.
