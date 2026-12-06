package calculator.domain;

/**
 * Display modes of the calculator, mirroring the Casio MS-80VER II indicators.
 * NORMAL is the plain arithmetic mode, RATE_SET edits the conversion rate and
 * ERROR shows "E" after an overflow or a division by zero.
 */
public enum DisplayMode {

    /** Plain arithmetic mode. */
    NORMAL,

    /** The rate editor is open (the "Rate" indicator is lit). */
    RATE_SET,

    /** Error state: "E" on the display, every key locked except AC and C. */
    ERROR
}
