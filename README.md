# Calculadora JavaFX — estil Casio MS-80VER II

Aplicació d'escriptori escrita amb **JavaFX** que imita la calculadora de taula clàssica
**Casio MS-80VER II**: caixa metàl·lica blava, LCD verd-grisós de 8 dígits amb indicadors
d'estat a la part superior (`M`, `-`, `Euro`, `Rate`) i marcador de l'operador actiu a la
dreta de la pantalla.

## Funcions

### Aritmètica

- Les **quatre operacions bàsiques** (`+`, `-`, `×`, `÷`) amb **execució immediata** en
  cadena, com al dispositiu real: `2+3+` avalua `5` en prémer el segon `+`.
- Repetició de l'última operació amb `=`: `5+2==` dona `9`.
- **Percent** amb la lògica real de Casio: amb `×`/`÷` és un percentatge relatiu
  (`A×B%` = `A×B/100`); amb `+`/`-` calcula `A±A·B/100`.
- **Canvi de signe** (`+/-`) de l'entrada o el resultat actual.
- Aritmètica amb `BigDecimal` (10 dígits significatius, arrodoniment HALF_UP): sense
  artefactes de coma flotant binària (`0.1+0.2` mostra `0.3`).
- **Pantalla de 8 dígits** amb separador de milers; desbordament o divisió per zero
  mostren `E` i bloquegen el teclat fins a `AC`/`C`.

### Memòria independent

- Tecles **MC / MR / M- / M+** amb registre de memòria propi i indicadors `M` i `M-`.
- `AC` **no** esborra la memòria: només `MC` ho fa (composició del dispositiu real).

### Conversió de moneda (Local / Euro / RATE SET)

- Modes **Local** i **Euro** que converteixen el valor mostrat amb el tipus de canvi actiu
  (4 decimals).
- Mode **RATE SET** per editar el tipus de canvi; es desa a `data/settings.json` a través
  de la classe de persistència.
- Si el tipus de canvi és 0 o no s'ha definit, les tecles de conversió s'ignoren (sense error).

### Tecles i entrades especials

- **`00`** (doble zero), **`▶`** (retrocés d'un dígit) i distinció clara entre **`C`**
  (esborra l'entrada corrent) i **`AC`** (esborra-ho tot, excepte la memòria).
- Ratge decimal únic per entrada; un `.` sol es converteix en `0.`.
- Suport complet del **ratolí i del teclat físic** (dígits, operadors, `Enter`, `Backspace`,
  etc., mapats a les tecles virtuals).

### Aspecte

- Dissenys fidel al teclat de la MS-80VER II: fila superior estreta de funcions, cos de
  5 columnes amb tecles de memòria/edició a l'esquerra, dígits al centre i operadors a la dreta.
- LCD verd-grisós enfonsat amb dígits de 7 segments (tipografia **DSEG7 Classic**,
  llicència SIL OFL 1.1) i tecles amb relleu i estat premsat.

## Pila tècnica

| Component | Elecció |
| --- | --- |
| Llenguatge | Java 11 (nivell de codi font) sobre JDK 21 |
| IU | JavaFX 21 (via el connector `org.openjfx.javafxplugin`, al *classpath*, sense `module-info.java`) |
| Build | Gradle 8.14 (Kotlin DSL) amb *wrapper* commitejat |
| Tests | JUnit 5, tests de domini sense pantalla a `src/test/java/` |
| Patró | MVC estricte: lògica pura al paquet `calculator.domain` (zero imports `javafx.*`), FXML + CSS a la vista, un sol controlador com a pont |

## Estructura del projecte

```
build.gradle.kts / settings.gradle.kts   ← build Gradle (Java 11, JavaFX 21, JUnit 5)
gradlew / gradle/wrapper/…               ← wrapper de Gradle 8.14 (porta de validació: gradlew test)
src/main/java/calculator/
  Main.java                              ← arrencada: FXML, escena, CSS i tipografia
  ui/CalculatorController.java           ← l'únic controlador (pont FXML ↔ domini)
  domain/                                ← motor aritmètic, memòria, conversió i persistència
src/main/resources/
  fxml/calculator.fxml                   ← pantalla, compatible amb SceneBuilder
  styles/calculator.css                  ← acabat retro-metàl·lic
  fonts/DSEG7Classic-Bold.ttf            ← tipografia de 7 segments
src/test/java/calculator/domain/         ← tests unitaris JUnit 5 (sense pantalla)
data/settings.json                       ← tipus de canvi i mode de moneda actius
tasks/                                   ← una tasca Markdown per pas de construcció (T01-T06)
```

## Com executar-ho

Requisits: un JDK 21 (o un JDK 24 com a màxim per al Gradle 8.14) i xarxa la primera
vegada (Gradle descarrega JavaFX i les dependències).

```powershell
# Windows
.\gradlew.bat test    # executa els tests
.\gradlew.bat run     # arrenca la calculadora
```

```bash
# Linux
./gradlew test
./gradlew run
```

## Desenvolupament per tasques

El projecte s'ha construït amb un mètode basat en tasques (vegeu `PLAN.md` i `tasks/`):
sis passos — esquelet Gradle, motor aritmètic, memòria i conversió, disseny de la graella
FXML, CSS retro-metall i muntatge del controlador —, cadascun validat amb la suite de
tests completa abans de donar-lo per fet.

## Llicència

Aquest projecte es distribueix sota la llicència **MIT** (vegeu `LICENSE`): podeu
usar-lo, copiar-lo i modificar-lo lliurement, indicant la titularitat del copyright
(Josep Vicent Bellver i Castelló, 2026). La tipografia DSEG7 Classic és de Keshikan,
també sota la SIL Open Font License 1.1.
