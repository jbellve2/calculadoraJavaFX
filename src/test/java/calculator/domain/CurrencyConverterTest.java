package calculator.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

/**
 * Headless unit tests for {@link CurrencyConverter}: the rate editor, the EURO
 * and LOCAL conversions and the rule that a conversion without a usable rate is
 * simply ignored (never an error state).
 */
class CurrencyConverterTest {

    /** Opens the rate editor, types the given keys and stores the rate typed. */
    private static void editRate(CurrencyConverter converter, String keys) {
        converter.toggleRateSet();
        for (int i = 0; i < keys.length(); i++) {
            char c = keys.charAt(i);
            if (c >= '0' && c <= '9') {
                converter.typeRateDigit(c);
            } else if (c == '.') {
                converter.typeRateDot();
            }
        }
        // The Euro key (and the % key of the rate editor) stores the rate typed.
        converter.pressEuro(BigDecimal.ONE);
    }

    @Test
    void conversionWithoutRateIsIgnored() {
        CurrencyConverter converter = new CurrencyConverter();
        // No rate set: both conversion keys do nothing and no error state appears.
        assertNull(converter.pressEuro(new BigDecimal("100")));
        assertNull(converter.pressLocal(new BigDecimal("100")));
        assertEquals(CurrencyConverter.Mode.LOCAL, converter.getMode());
        assertFalse(converter.isEuroMode());
    }

    @Test
    void conversionWithZeroRateIsIgnored() {
        CurrencyConverter converter = new CurrencyConverter();
        // A settings file may store a zero rate: it must behave like no rate at all.
        converter.applySettings(BigDecimal.ZERO, CurrencyConverter.Mode.EURO);
        assertNull(converter.pressEuro(new BigDecimal("100")));
        assertNull(converter.pressLocal(new BigDecimal("100")));
        assertFalse(converter.isEuroMode());
    }

    @Test
    void roundTripAtRate161386ReturnsTheOriginalAmount() {
        CurrencyConverter converter = new CurrencyConverter();
        editRate(converter, "161.386");
        // The rate editor keeps four decimals, so 161.386 is stored as 161.3860.
        assertEquals(new BigDecimal("161.3860"), converter.getRate());
        assertTrue(converter.isEuroMode());
        BigDecimal original = new BigDecimal("1234.56");
        BigDecimal inEuros = converter.pressEuro(original);
        assertNotNull(inEuros);
        // 1234.56 x 161.386 = 199,240.7002: the ten digits the engine rounds to.
        assertEquals(new BigDecimal("199240.7002"), inEuros);
        BigDecimal backToLocal = converter.pressLocal(inEuros);
        // The way back divides by the same rate, so the amount comes back whole.
        assertNotNull(backToLocal);
        assertEquals(0, original.compareTo(backToLocal));
        assertTrue(backToLocal.toPlainString().startsWith("1234.56"));
    }

    @Test
    void rateEditorShowsTheRateBeingEdited() {
        CurrencyConverter converter = new CurrencyConverter();
        // A fresh calculator opens the editor with a rate of zero on the display.
        assertTrue(converter.toggleRateSet());
        assertEquals("0", converter.getRateDisplayText());
        // The first digit typed replaces the rate shown, it does not append to it.
        assertTrue(converter.typeRateDigit('1'));
        assertTrue(converter.typeRateDigit('6'));
        assertTrue(converter.typeRateDigit('1'));
        assertTrue(converter.typeRateDot());
        assertTrue(converter.typeRateDigit('3'));
        assertTrue(converter.typeRateDigit('8'));
        assertTrue(converter.typeRateDigit('6'));
        assertEquals("161.386", converter.getRateDisplayText());
        // A second Rate Set press leaves the editor without storing any rate.
        assertFalse(converter.toggleRateSet());
        assertFalse(converter.isRateSet());
        assertEquals(0, converter.getRate().compareTo(BigDecimal.ZERO));
        assertFalse(converter.isEuroMode());
    }

    @Test
    void editingAnExistingRateReplacesIt() {
        CurrencyConverter converter = new CurrencyConverter();
        editRate(converter, "161.386");
        assertTrue(converter.toggleRateSet());
        // The editor opens showing the active rate, ready to be replaced.
        assertEquals("161.386", converter.getRateDisplayText());
        assertTrue(converter.typeRateDigit('2'));
        assertEquals("2", converter.getRateDisplayText());
        converter.commitRate();
        assertEquals(new BigDecimal("2.0000"), converter.getRate());
    }

    @Test
    void conversionKeysCloseTheRateEditor() {
        CurrencyConverter converter = new CurrencyConverter();
        editRate(converter, "161.386");
        assertTrue(converter.isEuroMode());
        // With the editor closed, Euro converts (and Local brings the amount back).
        BigDecimal converted = converter.pressEuro(new BigDecimal("100"));
        // 100 x 161.386 = 16138.6 (the engine keeps the exact product here).
        assertEquals(0, new BigDecimal("16138.6").compareTo(converted));
        assertTrue(converter.toggleRateSet());
        // Inside the editor the Local key only closes it: nothing is converted.
        assertNull(converter.pressLocal(new BigDecimal("100")));
        assertFalse(converter.isRateSet());
        // And the editor was closed without storing a rate, so EURO mode stays on.
        assertTrue(converter.isEuroMode());
    }

    @Test
    void settingsWithoutUsableRateFallBackToLocalMode() {
        CurrencyConverter converter = new CurrencyConverter();
        editRate(converter, "161.386");
        assertTrue(converter.isEuroMode());
        // A damaged or missing settings file answers with the defaults.
        converter.applySettings(null, null);
        assertFalse(converter.isEuroMode());
        assertEquals(CurrencyConverter.Mode.LOCAL, converter.getMode());
        assertEquals(0, converter.getRate().compareTo(BigDecimal.ZERO));
        assertFalse(converter.isRateSet());
    }

    @Test
    void negativeRateCannotBeStored() {
        CurrencyConverter converter = new CurrencyConverter();
        converter.toggleRateSet();
        // A rate below zero is meaningless: committing it leaves the LOCAL mode.
        assertTrue(converter.typeRateDigit('1'));
        assertTrue(converter.typeRateDot());
        assertTrue(converter.typeRateDigit('5'));
        assertTrue(converter.toggleRateSign());
        assertEquals("-1.5", converter.getRateDisplayText());
        converter.commitRate();
        assertFalse(converter.isEuroMode());
        assertFalse(converter.isRateSet());
        assertEquals(0, converter.getRate().compareTo(BigDecimal.ZERO));
    }
}
