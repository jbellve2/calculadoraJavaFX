package calculator.domain;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Currency conversion of the calculator: the LOCAL and EURO modes, the active
 * conversion rate and the RATE SET editor of the real Casio MS-80VER II.
 *
 * <p>Three keys drive it:</p>
 * <ul>
 *   <li>{@code Local} converts the shown amount into the local currency (dividing
 *       by the rate) and closes the rate editor when it is open;</li>
 *   <li>{@code Euro} converts the shown amount into euros (multiplying by the
 *       rate) and, while the rate editor is open, stores the typed rate;</li>
 *   <li>{@code Rate Set} opens the rate editor, where the digits, the decimal
 *       point, {@code +/-} and {@code %} (dual function on the real device) edit
 *       the rate.</li>
 * </ul>
 *
 * <p>While the editor is open the calculator is in RATE SET mode: the display
 * shows the rate being typed instead of the amount, and the conversion keys are
 * ignored. With a rate of zero or no rate at all the conversion keys are
 * ignored too — the calculator never enters the error state because of a
 * conversion.</p>
 *
 * <p>Every conversion rounds with {@code MathContext(10, HALF_UP)}.</p>
 */
public class CurrencyConverter {

    /** Number of decimals the rate editor accepts. */
    private static final int RATE_DECIMALS = 4;

    /** Longest rate the editor accepts, in digits (sign and point do not count). */
    private static final int MAX_RATE_DIGITS = 8;

    /** Rounding context for every conversion (10 significant digits, HALF_UP). */
    private static final MathContext MATH_CONTEXT = new MathContext(10, RoundingMode.HALF_UP);

    /** Currency mode of the calculator. */
    public enum Mode {

        /** The local currency is shown as it is (no conversion). */
        LOCAL,

        /** Amounts are converted into euros with the active rate. */
        EURO
    }

    private Mode mode = Mode.LOCAL;
    private BigDecimal rate = BigDecimal.ZERO;
    private boolean rateSet;

    /** Text of the rate being edited (empty while the editor is closed). */
    private StringBuilder rateEntry = new StringBuilder();

    /**
     * True once a key has edited the rate. The editor opens showing the active
     * rate and the first key typed replaces it, exactly like the entry buffer of
     * the calculator, so this flag tells the two apart.
     */
    private boolean rateEntryEdited;

    /** Creates a converter in LOCAL mode without any rate set. */
    public CurrencyConverter() {
    }

    //<editor-fold desc="KEY INTENTS">

    /**
     * Presses {@code Local}: closes the rate editor (dropping the rate typed in
     * it) or converts the shown amount into the local currency.
     *
     * @param amount value shown on the display when the key was pressed
     * @return the converted amount, or null when the key has to be ignored
     *         (editor open, LOCAL mode, no rate set or a zero amount)
     */
    public BigDecimal pressLocal(BigDecimal amount) {
        if (rateSet) {
            cancelRateEditor();
            return null;
        }
        if (amount == null || mode == Mode.LOCAL || rate.signum() == 0 || amount.signum() == 0) {
            return null;
        }
        return amount.divide(rate, MATH_CONTEXT);
    }

    /**
     * Presses {@code Euro}: stores the rate typed in the editor and leaves it, or
     * converts the shown amount into euros.
     *
     * @param amount value shown on the display when the key was pressed
     * @return the converted amount, or null when the key has to be ignored
     *         (editor open, no rate set or a zero amount)
     */
    public BigDecimal pressEuro(BigDecimal amount) {
        if (rateSet) {
            commitRate();
            return null;
        }
        if (amount == null || rate.signum() == 0 || amount.signum() == 0) {
            return null;
        }
        return amount.multiply(rate, MATH_CONTEXT);
    }

    /**
     * Presses {@code Rate Set}: opens the rate editor showing the active rate, or
     * closes it without storing the value being typed.
     *
     * @return true when the editor stays open, false when it was closed
     */
    public boolean toggleRateSet() {
        if (rateSet) {
            cancelRateEditor();
            return false;
        }
        rateSet = true;
        rateEntry = new StringBuilder(rate.toPlainString());
        rateEntryEdited = false;
        return true;
    }

    /**
     * Types a digit (0-9) into the rate editor; ignored outside the editor. The
     * first digit typed replaces the rate shown when the editor opened.
     *
     * @return true when the digit was added to the rate being typed
     */
    public boolean typeRateDigit(char digit) {
        if (!rateSet || digit < '0' || digit > '9') {
            return false;
        }
        if (!rateEntryEdited) {
            // The first key restarts the entry: the old rate is only a starting point.
            rateEntry = new StringBuilder();
            rateEntryEdited = true;
        }
        if (countDigits(rateEntry.toString()) >= MAX_RATE_DIGITS) {
            return false;
        }
        rateEntry.append(digit);
        return true;
    }

    /**
     * Types the decimal point into the rate editor; ignored when one is there
     * already or when the editor is closed.
     *
     * @return true when the point was added
     */
    public boolean typeRateDot() {
        if (!rateSet) {
            return false;
        }
        if (!rateEntryEdited) {
            rateEntry = new StringBuilder();
            rateEntryEdited = true;
        }
        if (rateEntry.indexOf(".") >= 0) {
            return false;
        }
        rateEntry.append('.');
        return true;
    }

    /**
     * Toggles the sign of the rate being typed (the {@code +/-} key inside the
     * editor).
     *
     * @return true when the sign changed
     */
    public boolean toggleRateSign() {
        if (!rateSet) {
            return false;
        }
        if (!rateEntryEdited) {
            rateEntry = new StringBuilder(rate.toPlainString());
            rateEntryEdited = true;
        }
        if (rateEntry.length() > 0 && rateEntry.charAt(0) == '-') {
            rateEntry.deleteCharAt(0);
        } else {
            rateEntry.insert(0, '-');
        }
        return true;
    }

    /**
     * Stores the rate typed in the editor and closes it (the {@code Euro} key and
     * the {@code %} key of the rate editor). A rate that is not a positive number
     * is dropped, so the editor can never store a meaningless conversion factor.
     */
    public void commitRate() {
        if (!rateSet) {
            return;
        }
        BigDecimal typed = parseRate(rateEntry.toString());
        if (typed != null && typed.signum() > 0) {
            rate = typed;
            mode = Mode.EURO;
        }
        closeRateEditor();
    }

    /**
     * Closes the rate editor, dropping the value being typed (the {@code C} and
     * {@code Local} keys, and a second press of {@code Rate Set}).
     */
    public void cancelRateEditor() {
        closeRateEditor();
    }

    //</editor-fold>

    //<editor-fold desc="STATE ACCESSORS">

    /** Current currency mode (LOCAL or EURO). */
    public Mode getMode() {
        return mode;
    }

    /** True while the calculator converts amounts into euros. */
    public boolean isEuroMode() {
        return mode == Mode.EURO;
    }

    /** True while the rate editor is open (the "Rate" indicator is lit). */
    public boolean isRateSet() {
        return rateSet;
    }

    /** Active conversion rate, rounded to four decimals (zero when unset). */
    public BigDecimal getRate() {
        return rate.setScale(RATE_DECIMALS, RoundingMode.HALF_UP);
    }

    /** Text shown on the display while the rate editor is open. */
    public String getRateDisplayText() {
        if (rateEntry.length() == 0) {
            return formatRate(BigDecimal.ZERO);
        }
        return groupDigits(rateEntry.toString());
    }

    //</editor-fold>

    //<editor-fold desc="PERSISTENCE SUPPORT">

    /**
     * Loads a stored configuration (used by {@code SettingsRepository} when a
     * settings file is read).
     *
     * @param storedRate stored rate, null or zero meaning "no rate set"
     * @param storedMode stored currency mode, null meaning {@link Mode#LOCAL}
     */
    public void applySettings(BigDecimal storedRate, Mode storedMode) {
        Mode loadedMode = (storedMode == null) ? Mode.LOCAL : storedMode;
        if (storedRate == null || storedRate.signum() == 0) {
            // No usable rate: the calculator works in LOCAL mode without a rate.
            reset();
            return;
        }
        rate = storedRate;
        // A stored LOCAL mode is only kept while the rate is exactly 1.0000: with
        // any other rate the conversion would do nothing and the calculator would
        // look frozen, so the rate editor stays the only way back into LOCAL mode.
        mode = (loadedMode == Mode.EURO || isNeutralRate(storedRate)) ? Mode.EURO : Mode.LOCAL;
        rateSet = false;
        rateEntry = new StringBuilder();
        rateEntryEdited = false;
    }

    /** Leaves the EURO mode and closes the rate editor (used by {@code AC}). */
    public void reset() {
        mode = Mode.LOCAL;
        rate = BigDecimal.ZERO;
        rateSet = false;
        rateEntry = new StringBuilder();
        rateEntryEdited = false;
    }

    //</editor-fold>

    //<editor-fold desc="HELPERS">

    /**
     * Leaves the rate editor without storing anything: the editor is only ever
     * closed through this method, so the three keys that close it ({@code Local},
     * {@code Euro} and {@code C}) all behave the same way.
     */
    private void closeRateEditor() {
        rateSet = false;
        rateEntry = new StringBuilder();
        rateEntryEdited = false;
    }

    /** True when the rate is exactly one, i.e. a conversion that changes nothing. */
    private boolean isNeutralRate(BigDecimal value) {
        return value.stripTrailingZeros().compareTo(BigDecimal.ONE) == 0;
    }

    /**
     * Parses the text typed in the rate editor.
     *
     * @return the value typed, or null when the text is not a usable number
     */
    private BigDecimal parseRate(String typed) {
        if (typed.length() == 0 || typed.equals("-") || typed.equals(".") || typed.equals("-.")) {
            return null;
        }
        try {
            return new BigDecimal(typed);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /** Formats a rate the way the editor shows it: four decimals, plain notation. */
    private String formatRate(BigDecimal value) {
        return value.setScale(RATE_DECIMALS, RoundingMode.HALF_UP).toPlainString();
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
