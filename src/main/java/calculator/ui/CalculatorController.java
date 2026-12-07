package calculator.ui;

import calculator.domain.CalcResult;
import calculator.domain.CalculatorEngine;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

/**
 * The only controller of the app: a thin bridge between the FXML view and the
 * calculator.domain classes. It holds no arithmetic, no number formatting and no display
 * state: every key (mouse click or physical key) calls one intent on CalculatorEngine and
 * repaints the LCD from the CalcResult that intent returns.
 *
 * KEYMAP (the two input paths must stay identical: the physical key is read in
 * onPhysicalKey, the virtual one in the onAction handler of the button):
 *
 *   physical key                          virtual key            engine intent
 *   0-9 and the numpad digits             the digit keys         engine.digit(that digit)
 *   ADD, MULTIPLY, DIVIDE, SUBTRACT       + - x /                engine.operator(that char)
 *   the printable + - * /                 + - x /                the same intent as the key
 *   ENTER and EQUALS                      the = key              engine.equals()
 *   DECIMAL, COMMA, PERIOD                the . key              engine.dot()
 *   BACK_SPACE                            the ▶ key              engine.back()
 *   ESCAPE                                the AC key             engine.clearAll()
 *   C                                     the C key              engine.clearEntry()
 *   N (negate)                            the +/- key            engine.sign()
 *   R (rate)                              the RATE SET key       engine.rateSet()
 *   L (local)                             the Local key          engine.convertToLocal()
 *   E (euro)                              the Euro key           engine.convertToEuro()
 *   M (memory recall)                     the MR key             engine.memoryRecall()
 *   U (memory add)                        the M+ key             engine.memoryAdd()
 *   W (memory subtract)                   the M- key             engine.memorySubtract()
 *   X (memory clear)                      the MC key             engine.memoryClear()
 *   every other key                       -                      no intent: repaint only
 *
 * The letters are the shortcuts of the real Casio keyboard layout, where the memory and
 * conversion keys have no twin on the physical keyboard; the 00 key has no physical twin
 * either, so it stays a mouse-only key. The OFF key is a power switch on the device, so it
 * keeps no intent at all and its handler only repaints.
 *
 * Focus traversal (acceptance criterion 6 of T04) is not declared here either: JavaFX 21
 * has no per-node traversal order property, so the Tab chain follows the order the nodes
 * are declared in. SceneTraversalEngine runs its ContainerTabOrder algorithm depth first
 * over the children list of each container and only looks at position for the arrow keys,
 * and Labels and separators are not focus traversable, so the chain runs through the
 * buttons: the top function row, then the memory and edit row, then the body rows one
 * after another (4 5 6 and the division key, then the 1 2 3 digits with the multiply and
 * minus keys before them and the plus key after 3, then equals, 0, 00 and dot), which
 * reaches "=" right after the minus and plus keys.
 */
public class CalculatorController {

    //<editor-fold desc="FXML COMPONENTS">

    /** The root pane of the calculator face. */
    @FXML
    private BorderPane BNPrincipal;

    /** The container holding the solar-panel strip and the LCD. */
    @FXML
    private VBox VBMarc;

    /** The decorative solar-panel strip above the LCD. */
    @FXML
    private Pane PNSolar;

    /** Memory register indicator ("M") on the LCD. */
    @FXML
    private Label LBLMemory;

    /** Memory sign indicator ("-") on the LCD. */
    @FXML
    private Label LBLSign;

    /** Currency indicator ("Euro") on the LCD. */
    @FXML
    private Label LBLEuro;

    /** RATE SET indicator ("Rate") on the LCD. */
    @FXML
    private Label LBLRate;

    /** The 8-digit display. */
    @FXML
    private Label LCDisplay;

    /** The pending operator marker on the right of the display. */
    @FXML
    private Label LBOperator;

    /** The narrow function row above the body grid (OFF, +/-, RATE SET, Local, Euro). */
    @FXML
    private HBox HBTopRow;

    /** The 5 x 5 body key grid. */
    @FXML
    private GridPane GNKeys;

    /** The OFF key (switches the calculator on again after AC). */
    @FXML
    private Button BTOFF;

    /** The sign change key (+/-). */
    @FXML
    private Button BTSign;

    /** The RATE SET key: edits the conversion rate (doubles as the percent key). */
    @FXML
    private Button BTRateSet;

    /** The LOCAL currency key. */
    @FXML
    private Button BTLokal;

    /** The EURO currency key. */
    @FXML
    private Button BTEuro;

    /** The memory clear key (MC). */
    @FXML
    private Button BTMC;

    /** The memory recall key (MR). */
    @FXML
    private Button BTMR;

    /** The memory subtract key (M-). */
    @FXML
    private Button BTMemoryMinus;

    /** The memory add key (M+). */
    @FXML
    private Button BTMemoryPlus;

    /** The backspace key (the triangle on the real device). */
    @FXML
    private Button BTBack;

    /** The clear entry key (C). */
    @FXML
    private Button BTC;

    /** The all clear key (AC). */
    @FXML
    private Button BTAC;

    /** The digit key 7. */
    @FXML
    private Button BTSeven;

    /** The digit key 8. */
    @FXML
    private Button BTEight;

    /** The digit key 9. */
    @FXML
    private Button BTNine;

    /** The equals key (=), in the first cell of the last row of the body grid,
     *  beside the 0 key (column 0) and with the plus key's lower half in column 4. */
    @FXML
    private Button BTEquals;

    /** The division operator key. */
    @FXML
    private Button BTDivide;

    /** The digit key 4. */
    @FXML
    private Button BTFour;

    /** The digit key 5. */
    @FXML
    private Button BTFive;

    /** The digit key 6. */
    @FXML
    private Button BTSix;

    /** The multiplication operator key. */
    @FXML
    private Button BTMultiply;

    /** The subtraction operator key. */
    @FXML
    private Button BTMinus;

    /** The digit key 1. */
    @FXML
    private Button BTOne;

    /** The digit key 2. */
    @FXML
    private Button BTTwo;

    /** The addition operator key, two rows tall. */
    @FXML
    private Button BTPlus;

    /** The digit key 0. */
    @FXML
    private Button BTZero;

    /** The double zero key (00). */
    @FXML
    private Button BTDubleZero;

    /** The decimal point key. */
    @FXML
    private Button BTDot;

    /** The digit key 3. */
    @FXML
    private Button BTThree;

    //</editor-fold>

    //<editor-fold desc="GLOBAL VARIABLES">

    /**
     * The whole model of the calculator: CalculatorEngine owns its MemoryRegister and its
     * CurrencyConverter, so the controller only ever talks to the engine.
     */
    private final CalculatorEngine engine = new CalculatorEngine();

    //</editor-fold>

    //<editor-fold desc="METHODS">

    /**
     * The OFF key: a power switch on the real device and not a calculator intent, so it
     * leaves the display as it is. It keeps a handler because the FXML wires it here.
     */
    @FXML
    private void onTopFunctionKey() {
        repaint(engine.snapshot());
    }

    /** +/-: toggles the sign of the value shown. */
    @FXML
    private void onSignKey() {
        repaint(engine.sign());
    }

    /** RATE SET: opens or closes the rate editor (the key has no percent twin). */
    @FXML
    private void onPercentKey() {
        repaint(engine.rateSet());
    }

    /** Local: converts the value shown back into the local currency. */
    @FXML
    private void onLocalKey() {
        repaint(engine.convertToLocal());
    }

    /** Euro: converts the value shown into euros with the active rate. */
    @FXML
    private void onEuroKey() {
        repaint(engine.convertToEuro());
    }

    /** MC: empties the memory register (the only key that does). */
    @FXML
    private void onMemoryClearKey() {
        repaint(engine.memoryClear());
    }

    /** MR: recalls the memory register into the display. */
    @FXML
    private void onMemoryRecallKey() {
        repaint(engine.memoryRecall());
    }

    /** M-: subtracts the value shown from the memory register. */
    @FXML
    private void onMemoryMinusKey() {
        repaint(engine.memorySubtract());
    }

    /** M+: adds the value shown to the memory register. */
    @FXML
    private void onMemoryPlusKey() {
        repaint(engine.memoryAdd());
    }

    /** ▶: deletes the last digit of the current entry. */
    @FXML
    private void onBackspaceKey() {
        repaint(engine.back());
    }

    /** C: clears the current entry, the pending chain stays. */
    @FXML
    private void onClearEntryKey() {
        repaint(engine.clearEntry());
    }

    /** AC: resets the calculator, never the memory register. */
    @FXML
    private void onClearAllKey() {
        repaint(engine.clearAll());
    }

    /** Every digit key: the legend of the button is the digit typed. */
    @FXML
    private void onDigitKey(ActionEvent event) {
        repaint(engine.digit(pressedBy(event).getText().charAt(0)));
    }

    /** The equals key: evaluates the pending chain or repeats the last operation. */
    @FXML
    private void onEqualsKey() {
        repaint(engine.equals());
    }

    /** The four operator keys: the legend of the button says which one was pressed. */
    @FXML
    private void onOperatorKey(ActionEvent event) {
        repaint(engine.operator(operatorIntent(pressedBy(event).getText())));
    }

    /** The 00 key: appends two zeros to the entry buffer. */
    @FXML
    private void onDubleZeroKey() {
        repaint(engine.doubleZero());
    }

    /** The decimal point key. */
    @FXML
    private void onDotKey() {
        repaint(engine.dot());
    }

    /**
     * The physical keyboard, wired to the onKeyPressed attribute of the root BorderPane:
     * every key fires exactly the intent of its virtual twin, following the keymap table of
     * the class documentation. Wiring it in the FXML keeps the handler a named method (no
     * lambda) and keeps the document openable in SceneBuilder.
     */
    @FXML
    private void onPhysicalKey(KeyEvent event) {
        repaint(applyPhysicalKey(event));
    }

    /**
     * Prepares the screen before it is shown: the root pane becomes focus traversable and
     * asks for the focus, so the very first key typed already reaches onPhysicalKey (the
     * root is not in a Scene yet while this runs, which is why Main.java repeats the
     * request once the Scene exists), and the LCD is painted from the clean state of the
     * engine.
     */
    @FXML
    private void initialize() {
        BNPrincipal.setFocusTraversable(true);
        BNPrincipal.requestFocus();
        repaint(engine.snapshot());
    }

    /**
     * Paints one engine snapshot on the screen: the eight digits, the operator marker and
     * the four micro-indicators. Nothing here decides what a key means or how a number is
     * written; that is the job of calculator.domain.
     */
    private void repaint(CalcResult result) {
        LCDisplay.setText(result.getDisplayText());
        LBOperator.setText(operatorMarker(result.getOperator()));
        paintIndicator(LBLMemory, result.isMemoryActive());
        paintIndicator(LBLSign, result.isMemoryNegative());
        paintIndicator(LBLEuro, result.isEuroMode());
        paintIndicator(LBLRate, result.isRateSet());
    }

    /**
     * Runs the engine intent behind one physical key, mirroring the virtual key it copies:
     * the keymap table at the top of this class lists both columns. A key without a twin on
     * the calculator face changes nothing, so its snapshot comes back untouched.
     */
    private CalcResult applyPhysicalKey(KeyEvent event) {
        KeyCode code = event.getCode();
        char typed = typedChar(event);
        // The digits type themselves, on the main row and on the numpad alike.
        if (typed >= '0' && typed <= '9') {
            return engine.digit(typed);
        }
        switch (code) {
            case NUMPAD0:
                return engine.digit('0');
            case NUMPAD1:
                return engine.digit('1');
            case NUMPAD2:
                return engine.digit('2');
            case NUMPAD3:
                return engine.digit('3');
            case NUMPAD4:
                return engine.digit('4');
            case NUMPAD5:
                return engine.digit('5');
            case NUMPAD6:
                return engine.digit('6');
            case NUMPAD7:
                return engine.digit('7');
            case NUMPAD8:
                return engine.digit('8');
            case NUMPAD9:
                return engine.digit('9');
            case ADD:
                return engine.operator('+');
            case MULTIPLY:
                return engine.operator('*');
            case DIVIDE:
                return engine.operator('/');
            case SUBTRACT:
                return engine.operator('-');
            case ENTER:
            case EQUALS:
                return engine.equals();
            case DECIMAL:
            case COMMA:
            case PERIOD:
                return engine.dot();
            case BACK_SPACE:
                return engine.back();
            case ESCAPE:
                return engine.clearAll();
            case C:
                return engine.clearEntry();
            case N:
                return engine.sign();
            case R:
                return engine.rateSet();
            case L:
                return engine.convertToLocal();
            case E:
                return engine.convertToEuro();
            case M:
                return engine.memoryRecall();
            case U:
                return engine.memoryAdd();
            case W:
                return engine.memorySubtract();
            case X:
                return engine.memoryClear();
            default:
                break;
        }
        if (typed == '+' || typed == '-' || typed == '*' || typed == '/') {
            return engine.operator(typed);
        }
        // A layout that reaches "=" or an operator with another physical key (a Spanish
        // keyboard, for instance) still lands on the right intent through the text typed.
        if (typed == '=') {
            return engine.equals();
        }
        return engine.snapshot();
    }

    /**
     * Maps a key legend onto the operator character the engine works with: the face prints
     * the multiplication sign and the division sign, the engine wants '*' and '/'.
     */
    private char operatorIntent(String legend) {
        if (legend == null || legend.isEmpty()) {
            return '\0';
        }
        char first = legend.charAt(0);
        if (first == '\u00d7' || first == 'x' || first == 'X') {
            return '*';
        }
        if (first == '\u00f7') {
            return '/';
        }
        if (first == '+' || first == '-' || first == '*' || first == '/') {
            return first;
        }
        return '\0';
    }

    /** The character a key event typed, or '\0' when the key is not a printable one. */
    private char typedChar(KeyEvent event) {
        String text = event.getText();
        if (text == null || text.isEmpty()) {
            return '\0';
        }
        return text.charAt(0);
    }

    /**
     * The marker shown while an operator is pending: the face prints the multiplication
     * sign and the division sign, so the engine characters '*' and '/' are mapped back onto
     * them. No pending operator leaves the marker empty.
     */
    private String operatorMarker(char operator) {
        if (operator == '*') {
            return "\u00d7";
        }
        if (operator == '/') {
            return "\u00f7";
        }
        if (operator == '+' || operator == '-') {
            return String.valueOf(operator);
        }
        return "";
    }

    /** Shows an indicator only while its flag is on, so it takes no space when off. */
    private void paintIndicator(Label indicator, boolean on) {
        indicator.setVisible(on);
        indicator.setManaged(on);
    }

    /** The button that fired an action event. */
    private Button pressedBy(ActionEvent event) {
        return (Button) event.getSource();
    }

    //</editor-fold>
}
