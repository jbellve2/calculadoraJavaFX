package calculator.domain;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Independent memory register of the calculator (the MC / MR / M- / M+ keys of
 * the real Casio MS-80VER II).
 *
 * <p>{@code M+} adds and {@code M-} subtracts the shown value to the stored
 * amount, {@code MR} recalls it and {@code MC} clears it. The register keeps its
 * own sign: a negative amount keeps the M- micro-indicator lit until the
 * accumulated value becomes positive again or the memory is cleared. Clearing
 * the entry (C) or everything (AC) never touches this register.</p>
 *
 * <p>Accumulation runs on {@link BigDecimal} with
 * {@code MathContext(10, RoundingMode.HALF_UP)}, so the memory keeps at most ten
 * significant digits, exactly like the arithmetic engine.</p>
 */
public class MemoryRegister {

    /** Rounding context used while accumulating values into the register. */
    private static final MathContext MC = new MathContext(10, RoundingMode.HALF_UP);

    /** The stored amount; null while the register has never been used. */
    private BigDecimal value = BigDecimal.ZERO;

    /** Creates an empty register (no value stored yet). */
    public MemoryRegister() {
    }

    //<editor-fold desc="MEMORY KEYS">

    /**
     * Presses {@code M+}: adds the given value to the memory.
     *
     * @param amount value shown on the display when the key was pressed; null or
     *               zero amounts leave the register untouched
     */
    public void add(BigDecimal amount) {
        if (amount == null || amount.signum() == 0) {
            return;
        }
        value = value.add(amount, MC);
    }

    /**
     * Presses {@code M-}: subtracts the given value from the memory, so a
     * positive amount can turn the register negative (and light the M- indicator).
     *
     * @param amount value shown on the display when the key was pressed; null or
     *               zero amounts leave the register untouched
     */
    public void subtract(BigDecimal amount) {
        if (amount == null || amount.signum() == 0) {
            return;
        }
        value = value.subtract(amount, MC);
    }

    /**
     * Presses {@code MR}: recalls the stored amount.
     *
     * @return the stored value, or {@link BigDecimal#ZERO} when the register is empty
     */
    public BigDecimal recall() {
        return isActive() ? value : BigDecimal.ZERO;
    }

    /**
     * Presses {@code MC}: empties the register, so the M indicator goes out. This
     * is the only way to clear the memory: neither C nor AC touches it.
     */
    public void clear() {
        value = BigDecimal.ZERO;
    }

    //</editor-fold>

    //<editor-fold desc="STATE ACCESSORS">

    /** True while the register holds a value different from zero (M indicator). */
    public boolean isActive() {
        return value.signum() != 0;
    }

    /** True while the stored amount is negative (M- micro-indicator). */
    public boolean isNegative() {
        return value.signum() < 0;
    }

    /** Exact stored amount, for tests and for the controller's debugging tools. */
    public BigDecimal getValue() {
        return value;
    }

    //</editor-fold>
}
