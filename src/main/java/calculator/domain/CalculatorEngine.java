package calculator.domain;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Pure-Java arithmetic state machine of the calculator (no JavaFX imports).
 *
 * <p>It receives high-level key intents (digits, dot, operator, equals, percent,
 * sign, backspace, C, AC, double zero, the memory keys MC/MR/M-/M+ and the
 * conversion keys Local/Euro/Rate Set) and answers with an immutable
 * {@link CalcResult} snapshot. Internally it keeps an entry buffer (max 8 digits
 * + sign + one decimal point), a pending-operand/pending-operator pair evaluated
 * with immediate execution (chaining), a last-operation register so that a
 * repeated {@code =} repeats the last operation, the {@link MemoryRegister} of
 * the memory keys and the {@link CurrencyConverter} of the conversion keys.
 * Arithmetic runs on {@link BigDecimal} with {@code MathContext(10, HALF_UP)};
 * results with more than 8 significant digits and divisions by zero raise the
 * ERROR state.</p>
 *
 * <p>The entry buffer is a character string that may be empty (a fresh entry
 * started after an operator, {@code =} or {@code C}); an empty buffer displays
 * as "0". While the rate editor is open the buffer holds the rate being typed
 * instead, which is why the display shows it with four decimals.</p>
 */
public class CalculatorEngine {

    /** Internal state machine states (display states of the closed spec). */
    private enum State {
        ENTRY, OPERATOR_PENDING, RESULT, RATE_SET, ERROR
    }

    /** Rounding context for every operation (10 significant digits, HALF_UP). */
    private static final MathContext MC = new MathContext(10, RoundingMode.HALF_UP);

    /** Maximum number of digits accepted on the entry buffer. */
    private static final int MAX_ENTRY_DIGITS = 8;

    /** Maximum number of significant digits before the ERROR state is raised. */
    private static final int MAX_DISPLAY_DIGITS = 8;

    private State state = State.ENTRY;
    private StringBuilder entry = new StringBuilder("0");
    private BigDecimal pending = null;
    private char operator = '\0';
    private char lastOperator = '\0';
    private BigDecimal lastOperand = null;

    /** Independent memory register (MC/MR/M-/M+); AC never clears it. */
    private final MemoryRegister memory = new MemoryRegister();

    /** Currency conversion, the rate and the rate editor (Local/Euro/Rate Set). */
    private final CurrencyConverter converter = new CurrencyConverter();

    /** Creates a clean engine: ENTRY state showing "0", no pending operator. */
    public CalculatorEngine() {
    }

    //<editor-fold desc="KEY INTENTS">

    /**
     * Types one digit (0-9). In RESULT a digit starts a NEW entry (the result
     * and any pending chain are dropped); in OPERATOR_PENDING it starts a fresh
     * entry keeping the pending operand and operator; in RATE SET it edits the
     * rate being typed. Beyond the 8-digit cap extra digits are silently
     * truncated (no error).
     */
    public CalcResult digit(char c) {
        if (state == State.ERROR || c < '0' || c > '9') {
            return snapshot();
        }
        if (state == State.RATE_SET) {
            converter.typeRateDigit(c);
            return snapshot();
        }
        if (state == State.RESULT) {
            startNewEntry();
        } else if (state == State.OPERATOR_PENDING) {
            // The old operand text is replaced by the new entry (operand kept).
            state = State.ENTRY;
            entry = new StringBuilder();
        }
        // Leading zeros are not accumulated: on a plain zero entry (no decimal
        // point) the digit '0' is ignored and any other digit restarts the entry.
        if (isZeroEntry(entry.toString())) {
            if (c == '0') {
                return snapshot();
            }
            if (entry.indexOf(".") < 0) {
                entry = new StringBuilder();
            }
        }
        if (countDigits(entry.toString()) < MAX_ENTRY_DIGITS) {
            entry.append(c);
        }
        return snapshot();
    }

    /**
     * Types the decimal point: ignored when the entry already has one; a lone
     * "." starts a new entry as "0.". Inside the rate editor it edits the rate.
     */
    public CalcResult dot() {
        if (state == State.ERROR) {
            return snapshot();
        }
        if (state == State.RATE_SET) {
            converter.typeRateDot();
            return snapshot();
        }
        if (state == State.RESULT) {
            startNewEntry();
        } else if (state == State.OPERATOR_PENDING) {
            state = State.ENTRY;
            entry = new StringBuilder();
        }
        if (isZeroEntry(entry.toString())) {
            entry = new StringBuilder("0");
        }
        if (entry.indexOf(".") < 0) {
            entry.append('.');
        }
        return snapshot();
    }

    /**
     * Presses an arithmetic operator (+, -, * or /; the key labels x and ÷ are
     * accepted too). With immediate execution the pending operation is
     * evaluated right away, so "2+3+" shows 5 at the second '+'. Pressing an
     * operator again while one is pending only replaces it. Inside the rate
     * editor the operator keys do nothing.
     */
    public CalcResult operator(char op) {
        if (state == State.ERROR) {
            return snapshot();
        }
        if (state == State.RATE_SET) {
            // The operator keys neither calculate nor edit the rate: ignored.
            return snapshot();
        }
        char normalized = normalizeOperator(op);
        if (normalized == '\0') {
            return snapshot();
        }
        if (state == State.OPERATOR_PENDING) {
            operator = normalized;
            return snapshot();
        }
        BigDecimal value = currentValue();
        if (state == State.RESULT) {
            // Chaining: the result becomes the first operand of the new operation
            // and also arms the last-operation register (real-device behaviour:
            // "5+2=+ =" repeats "+7" and gives 14).
            pending = value;
            operator = normalized;
            lastOperator = normalized;
            lastOperand = value;
            state = State.OPERATOR_PENDING;
            return snapshot();
        }
        // ENTRY: evaluate the pending operation immediately, if any.
        if (pending != null && operator != '\0') {
            BigDecimal operand = value;
            BigDecimal result = apply(operator, pending, operand);
            if (result == null) {
                return errorSnapshot();
            }
            pending = result;
            lastOperator = operator;
            lastOperand = operand;
            operator = normalized;
            state = State.OPERATOR_PENDING;
        } else {
            pending = value;
            operator = normalized;
            lastOperator = '\0';
            lastOperand = null;
            state = State.OPERATOR_PENDING;
        }
        return snapshot();
    }

    /**
     * Presses {@code =}: evaluates the pending operation; a repeated {@code =}
     * repeats the last operation with its stored operand ("5+2==" gives 7 then 9).
     * Inside the rate editor the key does nothing.
     */
    public CalcResult equals() {
        if (state == State.ERROR || state == State.RATE_SET) {
            return snapshot();
        }
        if (state == State.OPERATOR_PENDING) {
            // No operand typed after the operator: "=" would execute a chain that
            // was already evaluated at the operator key (e.g. "2+3+" shows 5, so
            // "2+3+=" keeps 5). The key is ignored.
            return snapshot();
        }
        if (state == State.ENTRY) {
            if (pending != null && operator != '\0') {
                BigDecimal operand = currentValue();
                BigDecimal result = apply(operator, pending, operand);
                if (result == null) {
                    return errorSnapshot();
                }
                pending = result;
                lastOperator = operator;
                lastOperand = operand;
                operator = '\0';
                state = State.RESULT;
            }
            return snapshot();
        }
        // RESULT: "=" again repeats the last operation on the shown result.
        if (lastOperator != '\0' && lastOperand != null) {
            BigDecimal result = apply(lastOperator, currentValue(), lastOperand);
            finishOperation(result);
        }
        return snapshot();
    }

    /**
     * Presses {@code %}. With x or ÷ the operand is relative (A x B% = A x B/100);
     * with + or - it computes A +/- A*B/100. The percent applies to the current
     * entry, so "200+5%" gives 210 and "200x5%" gives 10. Without a pending
     * operator it takes the percent of the shown value ("50%" gives 0.5). Inside
     * the rate editor the same key doubles as the entry key of the rate: it
     * stores the rate typed so far and closes the editor.
     */
    public CalcResult percent() {
        if (state == State.ERROR) {
            return snapshot();
        }
        if (state == State.RATE_SET) {
            // Dual function of the key on the real device: store the edited rate.
            converter.commitRate();
            state = State.ENTRY;
            entry = new StringBuilder();
            pending = null;
            operator = '\0';
            lastOperator = '\0';
            lastOperand = null;
            return snapshot();
        }
        if (state == State.OPERATOR_PENDING) {
            // No operand typed yet: nothing to convert (e.g. "200+%" typed too early).
            return snapshot();
        }
        char op = operator;
        if (op == '\0') {
            // No pending operation: percent of the shown value (e.g. "50%" -> 0.5).
            BigDecimal result = currentValue().divide(BigDecimal.valueOf(100), MC);
            finishOperation(result);
            return snapshot();
        }
        BigDecimal operand = currentValue();
        BigDecimal effective;
        if (op == '*' || op == '/') {
            effective = operand.divide(BigDecimal.valueOf(100), MC);
        } else {
            effective = pending.multiply(operand, MC).divide(BigDecimal.valueOf(100), MC);
        }
        BigDecimal result = apply(op, pending, effective);
        if (result == null) {
            return errorSnapshot();
        }
        finishOperation(result);
        return snapshot();
    }

    /**
     * Presses {@code +/-}: toggles the sign of the current entry or of the
     * shown result only, never of an already-closed operand. Inside the rate
     * editor it toggles the sign of the rate being typed.
     */
    public CalcResult sign() {
        if (state == State.ERROR) {
            return snapshot();
        }
        if (state == State.RATE_SET) {
            converter.toggleRateSign();
            return snapshot();
        }
        if (state == State.OPERATOR_PENDING) {
            // The pending operand is already closed: the key is ignored.
            return snapshot();
        }
        if (state == State.ENTRY) {
            if (entry.length() > 0 && entry.charAt(0) == '-') {
                entry.deleteCharAt(0);
            } else {
                entry.insert(0, '-');
            }
            return snapshot();
        }
        // RESULT: toggle the sign of the shown result (the repeat register stays).
        pending = pending.negate();
        return snapshot();
    }

    /**
     * Presses the backspace key: deletes the last typed character; with one
     * digit left it returns to "0". Ignored in RESULT, RATE SET and ERROR states.
     */
    public CalcResult back() {
        if (state != State.ENTRY) {
            return snapshot();
        }
        if (entry.length() == 0) {
            return snapshot();
        }
        if (countDigits(entry.toString()) <= 1) {
            // One digit (or "0.") left: the entry returns to a plain "0".
            entry = new StringBuilder("0");
            return snapshot();
        }
        entry.deleteCharAt(entry.length() - 1);
        return snapshot();
    }

    /**
     * Presses {@code C} (clear entry): clears only the current entry; the
     * pending operand and operator survive so a corrected operand can be typed.
     * In RATE SET it closes the rate editor without storing the rate typed.
     */
    public CalcResult clearEntry() {
        if (state == State.ERROR) {
            return clearAll();
        }
        if (state == State.RATE_SET) {
            converter.cancelRateEditor();
            state = State.ENTRY;
            entry = new StringBuilder("0");
            return snapshot();
        }
        if (state == State.OPERATOR_PENDING) {
            // The pending operand is closed: keep it and let a fresh entry start.
            state = State.ENTRY;
            entry = new StringBuilder();
            return snapshot();
        }
        // ENTRY: only the typed number is cleared; the pending chain survives.
        entry = new StringBuilder("0");
        if (pending == null || operator == '\0') {
            lastOperator = '\0';
            lastOperand = null;
        }
        return snapshot();
    }

    /**
     * Presses {@code AC} (all clear): resets operand, operator, last-operation
     * register, the RATE SET and the ERROR state. The memory register is not
     * touched here: only MC clears it (real-device behaviour).
     */
    public CalcResult clearAll() {
        state = State.ENTRY;
        entry = new StringBuilder("0");
        pending = null;
        operator = '\0';
        lastOperator = '\0';
        lastOperand = null;
        converter.cancelRateEditor();
        return snapshot();
    }

    /**
     * Presses the double zero key: ignored when the entry is "0" or empty;
     * otherwise appends two zeros, respecting the 8-digit cap (extra digits
     * are truncated, no error). Inside the rate editor it edits the rate.
     */
    public CalcResult doubleZero() {
        if (state == State.ERROR) {
            return snapshot();
        }
        if (state == State.RATE_SET) {
            typeRateDigits("00");
            return snapshot();
        }
        if (state == State.RESULT) {
            startNewEntry();
        } else if (state == State.OPERATOR_PENDING) {
            state = State.ENTRY;
            entry = new StringBuilder();
        }
        String typed = entry.toString();
        if (isZeroEntry(typed)) {
            return snapshot();
        }
        if (countDigits(typed) < MAX_ENTRY_DIGITS) {
            entry.append('0');
        }
        if (countDigits(entry.toString()) < MAX_ENTRY_DIGITS) {
            entry.append('0');
        }
        return snapshot();
    }

    /**
     * Presses {@code MR}: recalls the memory into the display. The recalled
     * amount becomes the value shown (a RESULT), so an operation can be started
     * with it right away. An empty memory shows "0".
     */
    public CalcResult memoryRecall() {
        if (state == State.ERROR || state == State.RATE_SET) {
            return snapshot();
        }
        pending = memory.recall();
        operator = '\0';
        lastOperator = '\0';
        lastOperand = null;
        state = State.RESULT;
        return snapshot();
    }

    /**
     * Presses {@code M+}: adds the value shown on the display to the memory.
     * The amount on screen stays visible and the chain is not disturbed.
     */
    public CalcResult memoryAdd() {
        return changeMemory(true);
    }

    /**
     * Presses {@code M-}: subtracts the value shown on the display from the
     * memory, so a negative memory lights the M- micro-indicator.
     */
    public CalcResult memorySubtract() {
        return changeMemory(false);
    }

    /**
     * Presses {@code MC}: empties the memory register and turns the M indicator
     * off. This is the only key that clears the memory.
     */
    public CalcResult memoryClear() {
        memory.clear();
        return snapshot();
    }

    /**
     * Presses {@code Local}: converts the value shown into the local currency by
     * dividing it by the active rate, or closes the rate editor when it is open.
     * Without a rate set (or with a rate of 1, which converts to the same value)
     * the calculator already shows a local amount, so the key is ignored.
     */
    public CalcResult convertToLocal() {
        if (state == State.ERROR) {
            return snapshot();
        }
        if (state == State.RATE_SET) {
            // Inside the editor the key closes it instead of converting.
            converter.cancelRateEditor();
            state = State.ENTRY;
            entry = new StringBuilder();
            return snapshot();
        }
        BigDecimal converted = converter.pressLocal(currentValue());
        if (converted == null) {
            return snapshot();
        }
        finishOperation(converted);
        return snapshot();
    }

    /**
     * Presses {@code Euro}: converts the value shown into euros by multiplying it
     * with the active rate, or stores the rate typed in the rate editor and
     * leaves RATE SET mode. Without a rate set the key is ignored.
     */
    public CalcResult convertToEuro() {
        if (state == State.ERROR) {
            return snapshot();
        }
        if (state == State.RATE_SET) {
            // Inside the editor the key stores the rate typed instead of converting.
            converter.commitRate();
            state = State.ENTRY;
            entry = new StringBuilder();
            return snapshot();
        }
        BigDecimal converted = converter.pressEuro(currentValue());
        if (converted == null) {
            return snapshot();
        }
        finishOperation(converted);
        return snapshot();
    }

    /**
     * Presses {@code Rate Set}: opens the rate editor (the display shows the
     * rate with four decimals and the "Rate" indicator lights) or closes it
     * without storing the rate typed.
     */
    public CalcResult rateSet() {
        if (state == State.ERROR) {
            return snapshot();
        }
        if (converter.toggleRateSet()) {
            // The editor starts with the active rate on the display, ready to edit.
            state = State.RATE_SET;
            pending = null;
            operator = '\0';
            lastOperator = '\0';
            lastOperand = null;
        } else {
            state = State.ENTRY;
            entry = new StringBuilder("0");
        }
        return snapshot();
    }

    //</editor-fold>

    //<editor-fold desc="STATE ACCESSORS">

    /** Current display text with thousands separators ("E" in the ERROR state). */
    public String getDisplayText() {
        return snapshot().getDisplayText();
    }

    /** Active operator character ('+', '-', '*' or '/') or '\0' when none is pending. */
    public char getOperator() {
        return operator;
    }

    /** Current display mode (NORMAL, RATE_SET while the rate editor is open, ERROR). */
    public DisplayMode getMode() {
        if (state == State.ERROR) {
            return DisplayMode.ERROR;
        }
        if (state == State.RATE_SET) {
            return DisplayMode.RATE_SET;
        }
        return DisplayMode.NORMAL;
    }

    /** True while the ERROR state locks every key except AC and C. */
    public boolean isError() {
        return state == State.ERROR;
    }

    /** True while the memory register holds a value (the M indicator). */
    public boolean isMemoryActive() {
        return memory.isActive();
    }

    /** True while the memory holds a negative amount (the M- indicator). */
    public boolean isMemoryNegative() {
        return memory.isNegative();
    }

    /** Immutable snapshot of the whole display state (display text, mode, flags). */
    public CalcResult snapshot() {
        boolean editingRate = (state == State.RATE_SET);
        String text;
        boolean error = false;
        if (state == State.ERROR) {
            text = "E";
            error = true;
        } else if (editingRate) {
            text = converter.getRateDisplayText();
        } else if (state == State.ENTRY) {
            text = formatEntry(entry.toString());
        } else {
            text = formatValue(currentValue());
        }
        // The operator marker stays lit while an operation is pending (real-device
        // behaviour: the "+" indicator lights from "5+3" until "=" is pressed).
        char shownOperator = (state == State.OPERATOR_PENDING || state == State.ENTRY) ? operator : '\0';
        String rate = editingRate ? converter.getRateDisplayText() : null;
        boolean memoryActive = memory.isActive();
        boolean memoryNegative = memory.isNegative();
        boolean euroMode = converter.isEuroMode();
        return new CalcResult(text, getMode(), shownOperator, rate, memoryActive, memoryNegative,
                euroMode, !euroMode, editingRate, error);
    }

    //</editor-fold>

    //<editor-fold desc="HELPERS">

    /** Types a whole run of digits into the rate editor (the "00" key uses it). */
    private void typeRateDigits(String digits) {
        for (int i = 0; i < digits.length(); i++) {
            converter.typeRateDigit(digits.charAt(i));
        }
    }

    /** Adds (M+) or subtracts (M-) the value shown on the display into the memory. */
    private CalcResult changeMemory(boolean add) {
        if (state == State.ERROR || state == State.RATE_SET) {
            return snapshot();
        }
        BigDecimal value = currentValue();
        if (add) {
            memory.add(value);
        } else {
            memory.subtract(value);
        }
        return snapshot();
    }

    /** Maps the key labels (x, X and ÷ included) to the internal operator chars. */
    private char normalizeOperator(char op) {
        if (op == '+' || op == '-' || op == '*' || op == '/') {
            return op;
        }
        if (op == 'x' || op == 'X' || op == '\u00d7') {
            return '*';
        }
        if (op == '\u00f7') {
            return '/';
        }
        return '\0';
    }

    /** Value currently shown: the typed entry (ENTRY) or the pending operand/result. */
    private BigDecimal currentValue() {
        if (state == State.ENTRY) {
            return parseEntry(entry.toString());
        }
        return (pending == null) ? BigDecimal.ZERO : pending;
    }

    /**
     * Applies one operation with MathContext(10, HALF_UP).
     *
     * @return the result, or null when the operation is invalid (division by
     *         zero) or overflows the 8-significant-digit display.
     */
    private BigDecimal apply(char op, BigDecimal a, BigDecimal b) {
        BigDecimal result;
        try {
            if (op == '+') {
                result = a.add(b, MC);
            } else if (op == '-') {
                result = a.subtract(b, MC);
            } else if (op == '*') {
                result = a.multiply(b, MC);
            } else if (op == '/') {
                if (b.signum() == 0) {
                    return null;
                }
                result = a.divide(b, MC);
            } else {
                return null;
            }
        } catch (ArithmeticException ex) {
            return null;
        }
        if (isOverflow(result)) {
            return null;
        }
        return result;
    }

    /** Enters the ERROR state (display shows "E") and returns its snapshot. */
    private CalcResult errorSnapshot() {
        state = State.ERROR;
        return snapshot();
    }

    /**
     * Finishes the current operation: the result becomes the shown value. The
     * last-operation register is kept so that a repeated "=" keeps repeating.
     */
    private void finishOperation(BigDecimal result) {
        if (result == null) {
            state = State.ERROR;
            return;
        }
        pending = result;
        operator = '\0';
        state = State.RESULT;
    }

    /** True when the value does not fit in the 8-significant-digit display. */
    private boolean isOverflow(BigDecimal value) {
        return countDigits(value.stripTrailingZeros().toPlainString()) > MAX_DISPLAY_DIGITS;
    }

    /** Starts a fresh entry after "=" or an operator (drops the old chain). */
    private void startNewEntry() {
        state = State.ENTRY;
        entry = new StringBuilder();
        pending = null;
        operator = '\0';
        lastOperator = '\0';
        lastOperand = null;
    }

    /** True for a zero-like entry: empty, "0" or "-0" (no real number typed yet). */
    private boolean isZeroEntry(String typed) {
        return typed.length() == 0 || typed.equals("0") || typed.equals("-0");
    }

    /** Parses the typed entry buffer into a value (empty, "-" or "." count as zero). */
    private BigDecimal parseEntry(String typed) {
        if (typed.length() == 0 || typed.equals("-") || typed.equals(".") || typed.equals("-.")) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(typed);
    }

    /** Formats the typed entry buffer with thousands separators, keeping typed decimals. */
    private String formatEntry(String typed) {
        if (typed.length() == 0) {
            return "0";
        }
        int dot = typed.indexOf('.');
        if (dot < 0) {
            return groupDigits(typed);
        }
        String sign = typed.startsWith("-") ? "-" : "";
        String integer = typed.substring(sign.length(), dot);
        if (integer.equals("0")) {
            return sign + "0." + typed.substring(dot + 1);
        }
        return sign + groupDigits(integer) + "." + typed.substring(dot + 1);
    }

    /** Formats a computed value: plain notation, keeping the typed decimals. */
    private String formatValue(BigDecimal value) {
        BigDecimal stripped = value.stripTrailingZeros();
        if (stripped.scale() < 0) {
            stripped = stripped.setScale(0);
        }
        return groupDigits(stripped.toPlainString());
    }

    /** Inserts a thousands separator (",") in the integer part of a plain number. */
    private String groupDigits(String plain) {
        String sign = "";
        String number = plain;
        if (number.startsWith("-")) {
            sign = "-";
            number = number.substring(1);
        }
        String fraction = "";
        int dot = number.indexOf('.');
        if (dot >= 0) {
            fraction = number.substring(dot);
            number = number.substring(0, dot);
        }
        StringBuilder grouped = new StringBuilder();
        int written = 0;
        for (int i = number.length() - 1; i >= 0; i--) {
            if (written > 0 && written % 3 == 0) {
                grouped.append(',');
            }
            grouped.append(number.charAt(i));
            written++;
        }
        return sign + grouped.reverse().toString() + fraction;
    }

    /** Counts the digit characters of a string (the decimal point and sign do not count). */
    private int countDigits(String value) {
        int count = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c >= '0' && c <= '9') {
                count++;
            }
        }
        return count;
    }

    //</editor-fold>
}
