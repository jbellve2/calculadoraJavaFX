# T01 — Project skeleton, Gradle build and resources

**Status:** ready · **Depends on:** —

## Goal

Create the Gradle + JavaFX skeleton of the calculator so the app boots with the
7-segment font and a base stylesheet, before any logic or layout exists.

## What to build

- `settings.gradle.kts` and `build.gradle.kts` (Kotlin DSL): Java 11 source level on
  the JDK 21 toolchain, `application` plugin, `org.openjfx.javafxplugin` with JavaFX 21
  (`javafx { version = "21"; modules = ['javafx.controls', 'javafx.fxml'] }`), JUnit 5.
- Gradle wrapper 8.14 committed (`gradle/wrapper/`, `gradlew`, `gradlew.bat`); on Linux
  `gradlew` keeps its executable bit and LF endings (`.gitattributes` at the repo root
  enforces LF).
- `src/main/java/calculator/Main.java`: loads `fxml/calculator.fxml`, builds the
  `Scene`, attaches `styles/calculator.css`, loads the font with
  `Font.loadFont(Main.class.getResourceAsStream(...))` before the scene shows, fixes
  title and non-resizable size.
- `src/main/resources/fxml/calculator.fxml`: minimal placeholder screen (root with
  `fx:controller` pointing at `calculator.ui.CalculatorController` and one `Label`
  placeholder) so the app boots; T04 replaces it with the full layout.
- `src/main/resources/styles/calculator.css`: base stylesheet (plain background and
  text rules are enough at this stage; T05 does the real finish).
- `src/main/resources/fonts/DSEG7Classic-Bold.ttf`: add the DSEG7 Classic font (free
  license) and reference it later through `fontFamily` in CSS (JavaFX CSS has no
  `@font-face`). If the font file cannot be shipped, note it in the task report so
  T05 can use the monospaced fallback.
- `src/test/java/calculator/domain/`: empty test package with a trivial smoke test so
  `gradlew test` has something to run.

## Acceptance criteria

- [ ] `gradlew test` is green from the repo root (on Linux: `./gradlew test`).
- [ ] `gradlew run` (checked manually by the human, never by an agent) boots a window
      with the placeholder FXML, the stylesheet applied and the DSEG7 font loaded
      (no `Font.loadFont` warning in the console).
- [ ] No `module-info.java` anywhere; JavaFX comes only from the Gradle plugin.
- [ ] No lambda expressions (`->`) in any Java file.
- [ ] `gradlew` (the Unix script) is committed with its executable bit and LF endings.
- [ ] All text files keep LF endings (verified through `.gitattributes`).
