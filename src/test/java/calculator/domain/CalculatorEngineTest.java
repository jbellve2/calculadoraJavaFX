package calculator.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Headless oracle-table tests for {@link CalculatorEngine}: one named test per
 * edge-case rule of the closed spec in PLAN.md, plus the oracle chains listed
 * in tasks/T02-math-engine.md. No JavaFX classes and no real data files.
 */
class CalculatorEngineTest {

    /** Types a whole key sequence: digits, dots and the four operators. */
    private static String type(CalculatorEngine engine, String keys) {
        CalcResult result = null;
        for (int i = 0; i < keys.length(); i++) {
            char c = keys.charAt(i);
            if (c >= '0' && c <= '9') {
                result = engine.digit(c);
            } else if (c == '.' || c == ',') {
                result = engine.dot();
            } else if (c == '+' || c == '-' || c == 'x' || c == '/') {
                result = engine.operator(c);
            }
        }
        return result == null ? "" : result.getDisplayText();
    }

    @Test
    void chainingEvaluatesAtSecondOperator() {
        CalculatorEngine engine = new CalculatorEngine();
        engine.digit('2');
        engine.operator('+');
        engine.digit('3');
        CalcResult afterSecondPlus = engine.operator('+');
        // Immediate execution: "2+3+" already evaluated 5 at the second '+'.
        assertEquals("5", afterSecondPlus.getDisplayText());
        assertEquals('+', afterSecondPlus.getOperator());
        // "=" right after an operator executes nothing new: the chain was
        // already evaluated, so "2+3+=" keeps showing 5.
        assertEquals("5", engine.equals().getDisplayText());
    }

    @Test
    void repeatedEqualsRepeatsLastOperation() {
        CalculatorEngine engine = new CalculatorEngine();
        engine.digit('5');
        engine.operator('+');
        engine.digit('2');
        assertEquals("7", engine.equals().getDisplayText());
        // "5+2==" gives 9: the last operation repeats with its stored operand.
        assertEquals("9", engine.equals().getDisplayText());
    }

    @Test
    void repeatedMultiplyRepeatsLastOperation() {
        CalculatorEngine engine = new CalculatorEngine();
        // "5x2==" gives 10 then 20: the last operation repeats with its operand.
        type(engine, "5");
        engine.operator('x');
        type(engine, "2");
        assertEquals("10", engine.equals().getDisplayText());
        assertEquals("20", engine.equals().getDisplayText());
    }

    @Test
    void repeatedEqualsRepeatsLastMultiply() {
        CalculatorEngine engine = new CalculatorEngine();
        type(engine, "5");
        engine.operator('x');
        type(engine, "2");
        // "5x2=" gives 10 and a second "=" repeats "x2": 10 x 2 = 20.
        assertEquals("10", engine.equals().getDisplayText());
        assertEquals("20", engine.equals().getDisplayText());
    }

    @Test
    void overflowBeyondEightSignificantDigitsGivesError() {
        CalculatorEngine engine = new CalculatorEngine();
        assertEquals("99,999,999", type(engine, "99999999"));
        engine.operator('x');
        type(engine, "99999999");
        CalcResult result = engine.equals();
        assertEquals("E", result.getDisplayText());
        assertTrue(result.isError());
        assertEquals(DisplayMode.ERROR, result.getMode());
    }

    @Test
    void divisionByZeroGivesError() {
        CalculatorEngine engine = new CalculatorEngine();
        type(engine, "5");
        engine.operator('/');
        type(engine, "0");
        CalcResult result = engine.equals();
        assertEquals("E", result.getDisplayText());
        assertTrue(result.isError());
    }

    @Test
    void roundingAvoidsBinaryFloatArtifacts() {
        CalculatorEngine engine = new CalculatorEngine();
        assertEquals("0.1", type(engine, "0.1"));
        engine.operator('+');
        type(engine, "0.2");
        // MathContext(10, HALF_UP) must show exactly 0.3, not 0.30000000000000004.
        assertEquals("0.3", engine.equals().getDisplayText());
    }

    @Test
    void doubleZeroIgnoredWhenEntryIsZero() {
        CalculatorEngine engine = new CalculatorEngine();
        // Typing "0" then the "00" key must keep the plain "0" on the display.
        engine.digit('0');
        assertEquals("0", engine.doubleZero().getDisplayText());
        // A non-zero entry keeps the 8-digit cap: "12345678" + "00" truncates.
        engine.clearAll();
        assertEquals("12,345,678", type(engine, "12345678"));
        assertEquals("12,345,678", engine.doubleZero().getDisplayText());
        // "123456" + "00" fills the buffer exactly to eight digits.
        engine.clearAll();
        type(engine, "123456");
        assertEquals("12,345,600", engine.doubleZero().getDisplayText());
    }

    @Test
    void decimalPointAcceptedOnlyOnceAndLoneDotMeansZero() {
        CalculatorEngine engine = new CalculatorEngine();
        // A lone "." starts as "0." (a lone dot behaves like zero).
        assertEquals("0.", engine.dot().getDisplayText());
        assertEquals("0.5", type(engine, "5"));
        engine.clearAll();
        // A second point on the same entry is ignored.
        type(engine, "12.34");
        assertEquals("12.34", engine.dot().getDisplayText());
    }

    @Test
    void backspaceDeletesLastDigitAndStopsAtZero() {
        CalculatorEngine engine = new CalculatorEngine();
        type(engine, "123");
        assertEquals("12", engine.back().getDisplayText());
        assertEquals("1", engine.back().getDisplayText());
        // With one digit left the entry returns to "0" and stays there.
        assertEquals("0", engine.back().getDisplayText());
        assertEquals("0", engine.back().getDisplayText());
    }

    @Test
    void backspaceIgnoredAfterEquals() {
        CalculatorEngine engine = new CalculatorEngine();
        type(engine, "5");
        engine.operator('+');
        type(engine, "2");
        assertEquals("7", engine.equals().getDisplayText());
        // In RESULT the backspace key is ignored (the result stays on screen).
        assertEquals("7", engine.back().getDisplayText());
    }

    @Test
    void errorStateLocksEveryKeyExceptClearKeys() {
        CalculatorEngine engine = new CalculatorEngine();
        type(engine, "5");
        engine.operator('/');
        type(engine, "0");
        assertEquals("E", engine.equals().getDisplayText());
        // Every key except AC and C is ignored while in ERROR.
        assertEquals("E", engine.digit('7').getDisplayText());
        assertEquals("E", engine.dot().getDisplayText());
        assertEquals("E", engine.operator('+').getDisplayText());
        assertEquals("E", engine.equals().getDisplayText());
        assertEquals("E", engine.back().getDisplayText());
        assertEquals("E", engine.percent().getDisplayText());
        assertEquals("E", engine.sign().getDisplayText());
        assertEquals("E", engine.doubleZero().getDisplayText());
        // C and AC exit the error state back to a clean "0".
        assertEquals("0", engine.clearAll().getDisplayText());
        type(engine, "5");
        engine.operator('/');
        type(engine, "0");
        assertEquals("E", engine.equals().getDisplayText());
        assertEquals("0", engine.clearEntry().getDisplayText());
    }

    @Test
    void clearEntryKeepsPendingOperatorAndOperand() {
        CalculatorEngine engine = new CalculatorEngine();
        type(engine, "5");
        engine.operator('+');
        type(engine, "3");
        // C clears only the entry: the pending operand and operator survive.
        CalcResult cleared = engine.clearEntry();
        assertEquals("0", cleared.getDisplayText());
        assertEquals('+', cleared.getOperator());
        // Typing a corrected operand completes the original operation: 5 + 7 = 12.
        type(engine, "7");
        assertEquals("12", engine.equals().getDisplayText());
    }

    @Test
    void clearAllResetsEverythingExceptMemory() {
        CalculatorEngine engine = new CalculatorEngine();
        type(engine, "5");
        engine.operator('+');
        type(engine, "3");
        engine.equals();
        engine.clearAll();
        CalcResult reset = engine.snapshot();
        assertEquals("0", reset.getDisplayText());
        assertEquals('\0', reset.getOperator());
        assertFalse(reset.isError());
        // AC also exits the ERROR state.
        type(engine, "5");
        engine.operator('/');
        type(engine, "0");
        assertEquals("E", engine.equals().getDisplayText());
        CalcResult afterAc = engine.clearAll();
        assertEquals("0", afterAc.getDisplayText());
        assertFalse(afterAc.isError());
    }

    @Test
    void percentWithMultiplyIsRelativePercent() {
        CalculatorEngine engine = new CalculatorEngine();
        // 200 x 5% = 200 x 0.05 = 10 (relative percent with x and /).
        assertEquals("200", type(engine, "200"));
        engine.operator('x');
        type(engine, "5");
        assertEquals("10", engine.percent().getDisplayText());
    }

    @Test
    void percentWithPlusIsPercentOfFirstOperand() {
        CalculatorEngine engine = new CalculatorEngine();
        // 200 + 5% = 200 + 200*0.05 = 210 (percent of the first operand).
        type(engine, "200");
        engine.operator('+');
        type(engine, "5");
        assertEquals("210", engine.percent().getDisplayText());
    }

    @Test
    void percentWithDecimalOperandUnderPlusAndMultiply() {
        CalculatorEngine engine = new CalculatorEngine();
        // Oracle chain "123.45+123.45%": + means A + A*A/100 = 275.8490025,
        // which exceeds the 8-significant-digit display and raises E.
        type(engine, "123.45");
        engine.operator('+');
        type(engine, "123.45");
        CalcResult withPlus = engine.percent();
        assertEquals("E", withPlus.getDisplayText());
        assertTrue(withPlus.isError());
        // Oracle chain "123.45x123.45%": x means A * A/100 = 152.3990025 (E too).
        engine.clearAll();
        type(engine, "123.45");
        engine.operator('x');
        type(engine, "123.45");
        CalcResult withMultiply = engine.percent();
        assertEquals("E", withMultiply.getDisplayText());
        assertTrue(withMultiply.isError());
        // A smaller decimal operand keeps the result within 8 digits:
        // 123.45 x 2% = 123.45 x 0.02 = 2.469.
        engine.clearAll();
        type(engine, "123.45");
        engine.operator('x');
        type(engine, "2");
        assertEquals("2.469", engine.percent().getDisplayText());
    }

    @Test
    void signTogglesEntryAndResultButNotClosedOperand() {
        CalculatorEngine engine = new CalculatorEngine();
        // +/- on the entry toggles its sign.
        type(engine, "5");
        assertEquals("-5", engine.sign().getDisplayText());
        assertEquals("5", engine.sign().getDisplayText());
        // +/- on a result toggles the shown result.
        engine.clearAll();
        type(engine, "5");
        engine.operator('+');
        type(engine, "2");
        assertEquals("7", engine.equals().getDisplayText());
        assertEquals("-7", engine.sign().getDisplayText());
        // +/- on an already-closed operand (OPERATOR_PENDING) is ignored.
        engine.clearAll();
        type(engine, "5");
        engine.operator('+');
        assertEquals("5", engine.sign().getDisplayText());
    }

    @Test
    void operatorReplacementThenEqualsUsesTypedOperand() {
        CalculatorEngine engine = new CalculatorEngine();
        // "5+2+2=" evaluates 5+2 at the second '+', then +2 again -> 9.
        type(engine, "5");
        engine.operator('+');
        type(engine, "2");
        engine.operator('+');
        type(engine, "2");
        assertEquals("9", engine.equals().getDisplayText());
    }

    @Test
    void equalsRightAfterOperatorIsIgnored() {
        CalculatorEngine engine = new CalculatorEngine();
        // "5+2++=" : the second '+' evaluates 5+2 (7); the third '+' only replaces
        // the operator and "=" then executes nothing new, so 7 stays on screen.
        type(engine, "5");
        engine.operator('+');
        type(engine, "2");
        engine.operator('+');
        engine.operator('+');
        assertEquals("7", engine.equals().getDisplayText());
    }

    @Test
    void digitAfterEqualsStartsFreshEntry() {
        CalculatorEngine engine = new CalculatorEngine();
        type(engine, "5");
        engine.operator('+');
        type(engine, "2");
        assertEquals("7", engine.equals().getDisplayText());
        // A digit after '=' starts a NEW entry, dropping the result and the chain.
        assertEquals("3", type(engine, "3"));
        engine.operator('+');
        type(engine, "1");
        assertEquals("4", engine.equals().getDisplayText());
    }

    @Test
    void thousandsSeparatorsInDisplay() {
        CalculatorEngine engine = new CalculatorEngine();
        // The decimal point is not a digit: it never gets a thousands separator.
        assertEquals("1,234", type(engine, "1234"));
        engine.clearAll();
        assertEquals("12,345,678", type(engine, "12345678"));
        engine.clearAll();
        assertEquals("1,234.567", type(engine, "1234.567"));
    }

    @Test
    void memoryKeysKeepTheMemoryRegisterAcrossOperations() {
        CalculatorEngine engine = new CalculatorEngine();
        // M+ 12.50: the memory is positive, so only the M indicator lights.
        type(engine, "12.50");
        CalcResult added = engine.memoryAdd();
        assertTrue(added.isMemoryActive());
        assertFalse(added.isMemoryNegative());
        // M- 15: the memory turns negative, so the M- indicator lights as well.
        engine.clearAll();
        type(engine, "15");
        CalcResult subtracted = engine.memorySubtract();
        assertTrue(subtracted.isMemoryActive());
        assertTrue(subtracted.isMemoryNegative());
        // MC is the only key that turns both indicators off.
        CalcResult cleared = engine.memoryClear();
        assertFalse(cleared.isMemoryActive());
        assertFalse(cleared.isMemoryNegative());
    }

    @Test
    void clearAllKeepsTheMemoryAndRecallShowsTheNegativeValue() {
        CalculatorEngine engine = new CalculatorEngine();
        type(engine, "250");
        engine.memorySubtract();
        // AC clears the entry and the chain, never the memory (real-device rule).
        CalcResult reset = engine.clearAll();
        assertTrue(reset.isMemoryActive());
        assertTrue(reset.isMemoryNegative());
        // MR after AC (and after M-) shows the negative amount stored before it.
        CalcResult recalled = engine.memoryRecall();
        assertEquals("-250", recalled.getDisplayText());
        assertTrue(recalled.isMemoryNegative());
        // Only MC turns the M- indicator off again.
        assertFalse(engine.memoryClear().isMemoryActive());
    }

    @Test
    void conversionRoundTripAtRate161386ReturnsTheOriginalAmount() {
        CalculatorEngine engine = new CalculatorEngine();
        engine.rateSet();
        // Inside the rate editor the Euro key stores the rate typed (four decimals).
        type(engine, "161.386");
        engine.convertToEuro();
        type(engine, "1234.56");
        CalcResult inEuros = engine.convertToEuro();
        assertEquals("199,240.7002", inEuros.getDisplayText());
        // The way back divides by the same rate, so the amount comes back whole.
        assertEquals("1,234.56", engine.convertToLocal().getDisplayText());
    }

    @Test
    void conversionKeysWithoutRateAreIgnored() {
        CalculatorEngine engine = new CalculatorEngine();
        // With no rate set the conversion keys do nothing and never raise E.
        CalcResult euro = engine.convertToEuro();
        assertEquals("0", euro.getDisplayText());
        assertFalse(euro.isError());
        assertFalse(euro.isEuroMode());
        assertTrue(euro.isLocalMode());
        type(engine, "1234.56");
        CalcResult local = engine.convertToLocal();
        // LOCAL mode has no rate to convert with: the amount shown stays as it is.
        assertEquals("1,234.56", local.getDisplayText());
        assertFalse(local.isError());
        assertFalse(local.isEuroMode());
    }

    @Test
    void eightDigitCapTruncatesExtraDigitsWithoutError() {
        CalculatorEngine engine = new CalculatorEngine();
        // Nine typed digits: the ninth is silently truncated, no error state.
        CalcResult initial = engine.snapshot();
        assertEquals("0", initial.getDisplayText());
        type(engine, "123456789");
        CalcResult capped = engine.snapshot();
        assertEquals("12,345,678", capped.getDisplayText());
        assertFalse(capped.isError());
    }
}
