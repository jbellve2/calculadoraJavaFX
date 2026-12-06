# Entorn per a projectes JavaFX

Aquest repositori conté un **entorn genèric de treball** per crear aplicacions d'escriptori
amb **JavaFX**, obertes amb **IntelliJ IDEA**. No contenc (encara) cap aplicació: conté les
regles, els agents i la documentació de treball que es fan servir per construir-hi projectes
JavaFX amb el mateix mètode basat en tasques.

## Com treballar-hi

1. Escriu el pla del projecte a `PLAN.md` (objectiu, estructura, model de dades, funcions i
   la llista de tasques a la secció `## Tasks`).
2. Crea un fitxer per tasca a `tasks/` amb els seus criteris d'acceptació.
3. Executa `/next-task` (o demana que es continuï el desenvolupament per tasques) perquè
   l'agent **orchestrator** delegui la implementació al **programmer** i la validació al
   **reviewer**, i marcat la tasca com a feta només quan `gradlew test` és verd.

La configuració dels agents, skills i comandes és a `.agents/` (hi podeu accedir també per
la unió `.opencode/`).

## Normes fixes dels projectes JavaFX

Aquestes normes són a `AGENTS.md` i les segueixen els agents; són la raó de ser de l'entorn:

1. **Compatibilitat amb SceneBuilder.** Tots els fitxers `.fxml` s'han de poder obrir i
   editar amb SceneBuilder: un fitxer FXML per pantalla, arrel amb `fx:controller`, i un
   `fx:id` amb el seu camp `@FXML` per a cada control lligat al codi.
2. **Seccions dels controladors.** Cada classe controladora es divideix sempre en tres
   seccions comentades, en aquest ordre:
   - `// ===== FXML COMPONENTS =====` — tots els components FXML (`@FXML` amb `fx:id`);
   - `// ===== GLOBAL VARIABLES =====` — totes les variables globals estàtiques del projecte;
   - `// ===== METHODS =====` — la resta de mètodes (gestors `@FXML`, auxiliars públics i privats).
3. **Lògica de domini fora dels controladors.** Els càlculs, validacions i accés a dades viuen
   en classes Java plans, sense imports de `javafx.*`, i es proven amb JUnit 5 a `src/test/java/`.

## Estructura d'un projecte

Cada projecte que es construeixi aquí és un projecte **Gradle + JavaFX** a l'arrel del
repositori, llest per obrir amb IntelliJ IDEA:

```
/                      ← arrel del repositori (un projecte Gradle)
├── build.gradle       ← Java 21, plugin org.openjfx.javafxplugin, JUnit 5
├── settings.gradle
├── gradle/wrapper/…   ← Gradle wrapper commutat (gradlew / gradlew.bat)
├── src/main/java/     ← classe Main, un controlador per FXML, paquet de domini
├── src/main/resources/fxml/     ← pantalles FXML, compatibles amb SceneBuilder
├── src/main/resources/styles/   ← fulls d'estil CSS
├── src/test/java/     ← tests unitaris JUnit 5 del paquet de domini
├── data/              ← fitxers de dades (si cal), només via les classes de persistència
└── tasks/             ← un fitxer Markdown per tasca, amb els seus criteris d'acceptació
```

## Validació

- `gradlew test` és la porta d'entrada de cada tasca: una tasca només es marca com a feta
  quan tots els tests passen i es compleixen tots els criteris d'acceptació.
- `gradlew run` arrenca l'aplicació; cap agent l'executa mai de manera automàtica.
- Els tests mai no toquen els fitxers reals de `data/`: si necessiten dades, en fan una
  còpia en un directori temporal.

## Idioma

L'entorn (agents, skills, comandes, codi i comentaris) s'escriu sempre en **anglès**. L'únic
contingut en català és el text que veu l'usuari a la interfície i aquest `README.md`.
