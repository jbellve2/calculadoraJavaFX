# Entorn plantilla per a projectes JavaFX

Aquest repositori **no és una aplicació**: és una **plantilla d'entorn de treball** per crear
aplicacions d'escriptori amb **JavaFX** (Gradle + JavaFX 21, amb nivell de llenguatge **Java 11**
per defecte, obertes amb IntelliJ IDEA) amb OpenCode com a agent de programació. Conté les
regles, els agents, les *skills* i la documentació de treball que es fan servir per construir
qualsevol projecte JavaFX amb el mateix mètode basat en tasques.

Quan s'acaba un projecte, el repositori es buida (o se'n crea un de nou a partir d'aquesta
plantilla) i es torna a començar amb el projecte següent, amb les mateixes regles.

## Què conté

| Camí | Què hi ha |
| --- | --- |
| `AGENTS.md` | L'entorn de treball: flux de tasques, normes JavaFX fixes, agents i skills. |
| `PLAN.md` | **Plantilla** del pla de cada projecte (objectiu, estructura, model de dades, `## Tasks`). |
| `tasks/` | Un fitxer Markdown per tasca, amb els seus criteris d'acceptació. |
| `.agents/agents/` | `orchestrator` (primari), `programmer` i `reviewer` (subagents). |
| `.agents/commands/next-task.md` | La comanda `/next-task`, que executa una tasca. |
| `.agents/skills/` | `project-design` (disseny de pantalles) i `code-review` (llista de revisió). |
| `opencode.json` | Configuració d'OpenCode del projecte. |
| `.gitattributes` | Finals de línia LF i fitxers binaris: perquè `gradlew` i els fitxers de text es comportin igual a Linux i a Windows. |

> `.opencode/` és només un **enllaç** a `.agents/` (una *junction* de Windows o un *symlink* de
> Linux; a la feina, sempre s'escriu a `.agents/`). OpenCode descobreix els agents i les skills
> tant a `.opencode/` com a `.agents/`, així que l'enllaç és opcional i, si falta, tot funciona igual.

## Sistemes operatius: Linux primer

L'entorn està pensat per treballar **primer a Linux** (Ubuntu/Debian, GNOME) i també a Windows:

- Els scripts del *wrapper* de Gradle (`gradlew`) s'executen a Linux amb `./gradlew test`, i
  necessiten el **bit d'execució** i els **finals de línia LF**. Per això la plantilla porta un
  `.gitattributes` amb `* text=auto eol=lf`: respecteu-lo, perquè un `gradlew` amb CRLF a Linux
  falla amb `bad interpreter: /bin/bash^M`.
- Si genereu el *wrapper* a mà, a Linux (o WSL) cal donar-li el permís d'execució abans de
  commitejar-lo: `chmod +x gradlew` (a Windows, `git update-index --chmod=+x gradlew`).
- Les rutes del codi i dels tests es muntin amb `Path`/`Paths.get` i separadors de fitxers del
  sistema operatiu: mai lletres d'unitat (`C:\…`) ni barra invertida literal.
- JavaFX ve del plugin `org.openjfx.javafxplugin`, que descarrega les biblioteques natives del
  SO on s'executa (a Linux, els artefactes `…:linux`), així que cap projecte no hauria de
  necessitar `--add-opens`/`--add-exports` ni rutes de JDK concretes.
- La tipografia de la interfície és `System`: a Linux resol la lletra per defecte del sistema
  (normalment *DejaVu Sans* o *Cantarell*), que és més ampla que la de Windows. Per això les
  amplades es donen en px i les columnes de taula es deixen créixer (`PREF_CONTENT` o
  `CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN`) en lloc de fixar-les amb un `prefWidth` just.

## Com utilitzar la plantilla en un projecte nou

1. **Cloneu aquesta plantilla allà on vulgueu** (o bé useu *Use this template* a GitHub):

   ```bash
   # Linux (o WSL)
   git clone https://github.com/jbellve2/ProjectesJavaFX.git "$HOME/projectes/ElMeuProjecte"
   cd "$HOME/projectes/ElMeuProjecte"
   ```

   ```powershell
   # Windows (PowerShell)
   git clone https://github.com/jbellve2/ProjectesJavaFX.git "C:\projectes\ElMeuProjecte"
   cd "C:\projectes\ElMeuProjecte"
   ```

2. **Obriu la carpeta amb IntelliJ IDEA** (Community serveix; a Linux, amb el JDK 21 del
   sistema, p. ex. `sudo apt install openjdk-21-jdk`) i, si voleu que OpenCode també vegi
   `.opencode`, creeu-hi l'enllaç (és **opcional**: OpenCode ja llegeix `.agents/`):

   ```bash
   # Linux (o WSL)
   ln -s .agents .opencode
   ```

   ```powershell
   # Windows (cmd o PowerShell, segona opció: cal obrir-los com a administrador)
   mklink /J .opencode .agents
   ```

3. **Reescriviu `PLAN.md`** amb el pla concret del projecte: objectiu, estructura de carpetes,
   model de dades, llistat de funcions i, a la secció `## Tasks`, una línia per tasca amb el
   seu estat (`backlog`, `ready`, `in progress`, `in review`, `done`).

4. **Creeu un fitxer per tasca a `tasks/`** (`T01-…md`, `T02-…md`…) amb què s'ha de construir
   i els seus criteris d'acceptació.

5. **Munteu l'esquelet Gradle** del projecte: `build.gradle.kts` (nivell de llenguatge Java 11,
   plugin `org.openjfx.javafxplugin`, `application`, JUnit 5) i `settings.gradle.kts`, amb el
   *wrapper* de Gradle. La plantilla **no** inclou el *wrapper*: genereu-lo amb
   `gradle wrapper --gradle-version 8.14` (o deixeu que IntelliJ el genere) i **commiteu-lo**,
   perquè `gradlew test` és la porta de validació de cada tasca. A Linux, abans de commitejar-lo
   li doneu permís d'execució (`chmod +x gradlew`); a Windows, `git update-index --chmod=+x gradlew`.

6. **Executeu `/next-task`** a OpenCode, tantes vegades com tasques hi hagi. Cada execució
   agafa **una sola tasca** `[ready]`, la delega al `programmer`, la fa validar al `reviewer`
   (que executa `gradlew test`) i, si tot passa, la marca `[done]` i fa un commit `TXX: <títol>`.

## Blindar la plantilla perquè cap projecte hi faci push

Aquest repositori és la **plantilla**: el codi dels projectes no hi ha de tornar mai. Quan cloneu
la plantilla per treballar, el remot `origin` continua apuntant aquí i un `git push` distorsionaria
la plantilla. Dues maneres d'evitar-ho, totes dues reversibles:

- **Protecció de branca a GitHub (la que ho tapa tot).** A la web de `ProjectesJavaFX`:
  *Settings → Branches → Add branch protection rule*, amb el patró `master`, i activeu
  **Require a pull request before merging** i **Do not allow bypassing the above settings**.
  Així cap còpia descarregada hi pot fer push directe, encara que l'intenti. Per tornar-hi a
  permetre els pushes, editeu o esborreu la regla a *Settings → Branches → Branch protection rules*
  (cal ser-hi administrador).
- **Bloqueig local del remot (immediat, d'una màquina).** A la còpia de treball, desconnecteu
  l'`origin` de la plantilla:

  ```powershell
  git remote rename origin template          # la plantilla deixa de ser el remot de push
  git remote add origin <URL del remot propi del projecte>
  ```

  Si el projecte no té remot propi, n'hi ha prou amb desactivar el push d'`origin`:

  ```powershell
  git remote set-url --push origin https://github.com/jbellve2/ProjectesJavaFX-no-push.git
  ```

  (falla amb *repository not found*). Per reactivar-ho:
  `git remote set-url --push origin https://github.com/jbellve2/ProjectesJavaFX.git`.

A més, `opencode.json` manté `"git push*": "ask"`, així que cap agent d'OpenCode pot fer un push
sense que l'usuari l'aprovï expressament.

## Com funciona el mètode

- El pla (`PLAN.md`) és l'única font de veritat sobre l'ordre i l'estat de les tasques.
- L'**orchestrator** mai escriu codi: només tria la tasca, la delega i actualitza `PLAN.md`.
- El **programmer** implementa la tasca amb canvis petits i no toca mai `PLAN.md` ni `tasks/`.
- El **reviewer** només llegeix: comprova cada criteri d'acceptació, executa `gradlew test` i
  acaba amb un veredicte `PASS` o `FAIL`.
- Una tasca només es dona per feta quan **tots** els criteris d'acceptació es compleixen i
  **tots** els tests passen.

## Normes fixes dels projectes JavaFX

Són a `AGENTS.md` (secció *JavaFX project rules (fixed)*) i els agents les apliquen:

1. **Compatibilitat amb SceneBuilder.** Un fitxer FXML per pantalla, arrel amb `fx:controller`,
   i un `fx:id` amb el seu camp `@FXML` per a cada control lligat al codi.
2. **Prefixos dels `fx:id`.** Prefix del tipus de component + nom en PascalCase: `TFNom`,
   `TFCognom`, `LBMostraDades`. El camp `@FXML` manté el mateix nom.
3. **Tres seccions per controlador, amb els tags d'plegament d'IntelliJ.** Cada secció
   s'envolta amb `//<editor-fold desc="…">` … `//</editor-fold>`: `FXML COMPONENTS`,
   `GLOBAL VARIABLES` i `METHODS`, sense res fora d'elles (així IntelliJ les mostra com a
   regions plegables).
4. **Lògica de domini fora dels controladors.** Càlculs, validacions i accés a dades en classes
   Java plans, sense imports de `javafx.*`, provats amb JUnit 5 a `src/test/java/`.
5. **Classpath, no module path.** Cap projecte crea `module-info.java`: es compila i s'executa al
   classpath i JavaFX hi entra com a dependència del plugin `org.openjfx.javafxplugin`.
6. **Sense expressions lambda.** No hi ha `->` al codi Java: els gestors d'esdeveniments es lliguen
   al FXML amb `onAction="#mètode"` i els bucles substitueixen les cadenes de l'Stream API.
7. **CSS per defecte.** Tota pantalla carrega un full d'estil de `src/main/resources/styles/`;
   no s'usen atributs `style="-…"` inline ni crides `setStyle` escampades pel codi.
8. **Linux primer, Windows després.** Codi, tests i scripts han de funcionar a Linux (la màquina
   habitual) i a Windows: rutes muntades amb `Path`/`Paths.get`, sense lletres d'unitat ni barres
   invertides, finals de línia LF i `gradlew` amb el permís d'execució.

## Estructura d'un projecte

```
/                      ← arrel del repositori (un projecte Gradle)
├── .gitattributes     ← finals de línia LF i binaris (el projecte també s'executa a Linux)
├── build.gradle.kts   ← nivell de llenguatge Java 11, plugin org.openjfx.javafxplugin, JUnit 5
├── settings.gradle.kts
├── gradle/wrapper/…   ← Gradle wrapper (es genera per projecte i es commiteja)
├── src/main/java/     ← classe Main, un controlador per FXML, paquet de domini
├── src/main/resources/fxml/     ← pantalles FXML, compatibles amb SceneBuilder
├── src/main/resources/styles/   ← fulls d'estil CSS
├── src/test/java/     ← tests unitaris JUnit 5 del paquet de domini
├── data/              ← fitxers de dades (si cal), només via les classes de persistència
└── tasks/             ← un fitxer Markdown per tasca, amb els seus criteris d'acceptació
```

## Validació

- `gradlew test` és la porta d'entrada de cada tasca: no es marca com a feta si algun test falla.
  A Linux s'escriu `./gradlew test`; a Windows `gradlew.bat test` (o `.\gradlew.bat test`).
- `gradlew run` arrenca l'aplicació; cap agent l'executa mai de manera automàtica.
- Els tests mai no toquen els fitxers reals de `data/`: si necessiten dades, en fan una còpia
  en un directori temporal.

## Idioma

L'entorn (agents, skills, comandes, codi i comentaris) s'escriu sempre en **anglès**. L'únic
contingut en català és el text que veu l'usuari a la interfície i aquest `README.md`.

## Llicència

Aquest entorn plantilla es distribueix sota la llicència **MIT** (vegeu `LICENSE`):
podeu usar-lo, copiar-lo i modificar-lo lliurement, indicant la titularitat del copyright
(Josep Vicent Bellver i Castelló, 2026).
