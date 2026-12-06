package calculator.domain;

import java.math.BigDecimal;

/**
 * Immutable pair of settings kept in {@code data/settings.json}: the conversion
 * rate (four decimals, {@link BigDecimal#ZERO} when none is set) and the
 * currency mode. It carries no logic: it only moves the two values between the
 * converter and the {@link SettingsRepository} that stores them.
 */
public final class Settings {

    private final BigDecimal rate;
    private final CurrencyConverter.Mode mode;

    /**
     * @param rate conversion rate to store; null or zero means "no rate set"
     * @param mode currency mode to store; null means {@link CurrencyConverter.Mode#LOCAL}
     */
    public Settings(BigDecimal rate, CurrencyConverter.Mode mode) {
        this.rate = (rate == null) ? BigDecimal.ZERO : rate;
        this.mode = (mode == null) ? CurrencyConverter.Mode.LOCAL : mode;
    }

    /** The settings used when there is no settings file (LOCAL mode, no rate). */
    public static Settings defaults() {
        return new Settings(BigDecimal.ZERO, CurrencyConverter.Mode.LOCAL);
    }

    public BigDecimal getRate() {
        return rate;
    }

    public CurrencyConverter.Mode getMode() {
        return mode;
    }

    @Override
    public String toString() {
        return "Settings[rate=" + rate.toPlainString() + ", mode=" + mode + "]";
    }
}
