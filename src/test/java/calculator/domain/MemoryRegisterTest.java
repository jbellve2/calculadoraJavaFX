package calculator.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

/**
 * Headless unit tests for {@link MemoryRegister}: the register keeps its own
 * sign, an empty register recalls zero and only MC (never C or AC) empties it.
 */
class MemoryRegisterTest {

    @Test
    void emptyRegisterRecallsZeroWithoutIndicators() {
        MemoryRegister memory = new MemoryRegister();
        assertFalse(memory.isActive());
        assertFalse(memory.isNegative());
        assertEquals(BigDecimal.ZERO, memory.recall());
    }

    @Test
    void accumulationKeepsTheSignOfTheStoredAmount() {
        MemoryRegister memory = new MemoryRegister();
        // M+ 12.50 and M+ -2.50: the register keeps a positive 10.
        memory.add(new BigDecimal("12.50"));
        memory.add(new BigDecimal("-2.50"));
        assertTrue(memory.isActive());
        assertFalse(memory.isNegative());
        // M- 15 turns the register negative: the M- indicator has to light up.
        memory.subtract(new BigDecimal("15"));
        assertTrue(memory.isActive());
        assertTrue(memory.isNegative());
        assertEquals(new BigDecimal("-5.00"), memory.recall());
        // M+ 5 cancels the debt: the register is empty again, so M goes out.
        memory.add(new BigDecimal("5"));
        assertFalse(memory.isNegative());
        assertFalse(memory.isActive());
        assertEquals(BigDecimal.ZERO, memory.recall());
    }

    @Test
    void subtractingFromAnEmptyRegisterMakesItNegative() {
        MemoryRegister memory = new MemoryRegister();
        // M- 250 on a fresh register: the memory is negative, not empty.
        memory.subtract(new BigDecimal("250"));
        assertTrue(memory.isActive());
        assertTrue(memory.isNegative());
        assertEquals(new BigDecimal("-250"), memory.recall());
    }

    @Test
    void zeroAmountsCannotWriteTheMemory() {
        MemoryRegister memory = new MemoryRegister();
        // A zero display (or an empty one) must not light the M indicator.
        memory.add(BigDecimal.ZERO);
        memory.subtract(BigDecimal.ZERO);
        memory.add(null);
        assertFalse(memory.isActive());
        assertEquals(BigDecimal.ZERO, memory.recall());
    }

    @Test
    void clearIsTheOnlyKeyThatEmptiesTheRegister() {
        MemoryRegister memory = new MemoryRegister();
        memory.subtract(new BigDecimal("250"));
        assertTrue(memory.isNegative());
        memory.clear();
        assertFalse(memory.isActive());
        assertFalse(memory.isNegative());
        assertEquals(BigDecimal.ZERO, memory.recall());
    }
}
