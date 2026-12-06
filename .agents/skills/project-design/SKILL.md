---
name: project-design
description: Design rules for JavaFX screens (FXML and CSS), which must look like a finished product, not a prototype. Use when writing or changing FXML or CSS for any screen, and when reviewing screen markup or styles.
---

# Screen design

The screens must look like a finished product, not a prototype. Follow every rule below.

## SceneBuilder compatibility (hard rule)

- Every `.fxml` file must open and save again in SceneBuilder without loss: one FXML file per screen or dialog, standard JavaFX controls and layouts only (anything else must already be a dependency in `build.gradle.kts`), and an `fx:controller` attribute on the root element pointing at the controller class.
- Every control referenced from code carries an `fx:id` **and** a matching `@FXML` field. No node lookups by id at runtime.
- `fx:id` names follow the prefix convention: control-type prefix + PascalCase name (`TFNom`, `TFCognom`, `LBMostraDades`), with the same name on the `@FXML` field.
- Fixed positions (`AnchorPane` with explicit `layoutX/Y`) are allowed only for single fixed-size dialogs; every resizable screen uses real layout containers.

## Structure

- One FXML file per screen or dialog, with a controller class of the same name (`Main.fxml` ↔ `MainController.java`).
- The window title, menu and toolbar (when the screen has them) are part of the FXML, not assembled in code.
- Each screen has a clear visual hierarchy: a title or `Label` with `styleClass="h1"`-style emphasis at the top, grouped `TitledPane` or `GridPane` sections below, and action buttons at the bottom or top-right.

## Styles

- All styles live in `.css` files under `src/main/resources/styles/`. No `setStyle("…")` calls scattered in controllers and no inline `style` attributes in FXML beyond what SceneBuilder itself writes.
- Colors, spacing and radii are defined once as `.root` style-class variables in the main stylesheet and reused from there.
- One single font family: `System` (the platform default — it resolves to a different face on Linux than on Windows, so never size a control to fit an exact string width), base size 13px or more.
- Content is centered with a sensible maximum width; blocks are cards: white background, soft border, rounded corners, sitting on a light-gray background (`-fx-background-color` on the wrapper `Pane`).

## Tables

- Use `TableView` with typed columns and a `Callback` cell factory; never a `GridPane` faking a grid.
- Row height stays compact (one line of content per row); column widths use `CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN` or explicit prefWidth, never a horizontal scrollbar on a 1280px window.
- The first column (the name column) stays visible when scrolling horizontally (`TableView.setColumnResizePolicy` + a frozen column when available, or a duplicated leading label column).

## States

- States are shown as badges: a `Label` with a `styleClass` per state — green for done, amber for late, gray for pending.
- Color is never the only cue: the text is always there.

## Density

- The main table is the centerpiece of the screen and must be compact: cell padding small, single-line rows, never taller than 40px per row.
- Row actions (Edit, Delete) are small `Button` nodes with `styleClass="flat"` (text-only, no background, no border) sitting beside the row content, not stacked below it.
- A header cell is narrow: column titles may wrap to two lines; the date, the days and the actions sit on one line of small text below the title.

## Focus and keyboard

- Every interactive control is reachable with `Tab`: set `nextFocus` explicitly when the natural traversal order does not match the visual order.
- `Enter` triggers the screen's default action (`Button.setDefaultButton`), `Escape` cancels dialogs (`Button.setCancelButton`).
- Delete actions ask for confirmation with a `Alert`/`Dialog` before acting, and are visually distinct from the other buttons (red text or `styleClass="danger"`).

## Accessibility

- AA text contrast against the card background.
- Every `TextField`/`DatePicker`/`ComboBox` has a `Label` with `labelFor` pointing at it, or an `accessibleText` property.
- Nothing that depends on the mouse alone: context menus and shortcuts are nice, keyboard-only operation is required.

## Messages

- While data loads, when it cannot be loaded or saved, and when a list is empty, the screen shows a clear message in Catalan (a `Label` or an `Alert`), never a blank area or a silent failure.

## Window sizing

- The main window must look right from 1024×768 up (a classroom projector and a laptop): set `minWidth`/`minHeight` on the `Scene` and let the content grow, never a fixed `prefWidth`/`prefHeight` that clips content on small screens.
