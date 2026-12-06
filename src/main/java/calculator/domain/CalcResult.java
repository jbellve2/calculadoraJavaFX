package calculator.domain;

/**
 * Immutable snapshot of what the calculator shows at one moment: the display
 * text (thousands separators, max 8 digits), the display mode, the active
 * operator character, the rate being edited and the indicator flags. The
 * controller only reads this object to paint the screen; it never mutates it.
 */
public final class CalcResult {

    private final String displayText;
    private final DisplayMode mode;
    private final char operator;
    private final String rate;
    private final boolean memoryActive;
    private final boolean memoryNegative;
    private final boolean euroMode;
    private final boolean localMode;
    private final boolean rateSet;
    private final boolean error;

    /**
     * @param displayText    display string, e.g. "1,234.567" or "E"
     * @param mode           current display mode
     * @param operator       active operator ('+', '-', '*' or '/'), or '\0' when none
     * @param rate           rate shown while the rate editor is open (four
     *                       decimals), or null while it is closed
     * @param memoryActive   true when the memory register holds a value (M indicator)
     * @param memoryNegative true when the memory value is negative (M- indicator)
     * @param euroMode       true when the Euro conversion mode is active
     * @param localMode      true when the Local (no conversion) mode is active
     * @param rateSet        true while the rate editor is open (Rate indicator)
     * @param error          true in the ERROR state (overflow or division by zero)
     */
    public CalcResult(String displayText, DisplayMode mode, char operator, String rate, boolean memoryActive,
            boolean memoryNegative, boolean euroMode, boolean localMode, boolean rateSet, boolean error) {
        this.displayText = displayText;
        this.mode = mode;
        this.operator = operator;
        this.rate = rate;
        this.memoryActive = memoryActive;
        this.memoryNegative = memoryNegative;
        this.euroMode = euroMode;
        this.localMode = localMode;
        this.rateSet = rateSet;
        this.error = error;
    }

    public String getDisplayText() {
        return displayText;
    }

    public DisplayMode getMode() {
        return mode;
    }

    /** Active operator character ('+', '-', '*' or '/') or '\0' when none is pending. */
    public char getOperator() {
        return operator;
    }

    /** Rate shown on the display while the rate editor is open, or null when closed. */
    public String getRate() {
        return rate;
    }

    public boolean isMemoryActive() {
        return memoryActive;
    }

    public boolean isMemoryNegative() {
        return memoryNegative;
    }

    public boolean isEuroMode() {
        return euroMode;
    }

    public boolean isLocalMode() {
        return localMode;
    }

    public boolean isRateSet() {
        return rateSet;
    }

    public boolean isError() {
        return error;
    }
}
