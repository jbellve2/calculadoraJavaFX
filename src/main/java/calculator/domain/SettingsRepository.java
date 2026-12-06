package calculator.domain;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * The only class allowed to read and write {@code data/settings.json}.
 *
 * <p>The file keeps the two settings of the currency converter, the active rate
 * (four decimals) and the currency mode, as one flat JSON object:</p>
 *
 * <pre>{ "rate": 161.386, "mode": "EURO" }</pre>
 *
 * <p>Every path is built with {@code java.nio.file.Path} (never a drive letter
 * or a hard-coded separator), so the same code works on Linux and on Windows. A
 * missing, unreadable or damaged file answers with the defaults — LOCAL mode and
 * no rate — and never throws: the calculator must start on a machine where the
 * file does not exist yet. Writes are atomic: the text is copied to a temporary
 * file in the same folder first and that copy then replaces the real file, so an
 * interrupted write can never leave a half-written settings file behind.</p>
 */
public class SettingsRepository {

    /** Name of the settings file inside the data folder. */
    private static final String SETTINGS_FILE_NAME = "settings.json";

    private final Path dataDir;

    /**
     * Creates a repository working on the given data folder (for example the
     * {@code data} folder of the project, or a temporary folder in tests).
     *
     * @param dataDir folder holding {@code settings.json}; relative paths are
     *                resolved against the current working directory
     */
    public SettingsRepository(Path dataDir) {
        this.dataDir = dataDir.toAbsolutePath().normalize();
    }

    //<editor-fold desc="READING AND WRITING">

    /**
     * Reads the settings from {@code data/settings.json}.
     *
     * @return the stored settings, or the defaults (LOCAL mode, no rate) when the
     *         file is missing, empty, unreadable or not valid JSON
     */
    public Settings load() {
        Path file = settingsFile();
        String text;
        try {
            if (!Files.isReadable(file)) {
                return Settings.defaults();
            }
            text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            return Settings.defaults();
        }
        BigDecimal rate = parseRate(text);
        CurrencyConverter.Mode mode = parseMode(text);
        if (rate == null || rate.signum() == 0) {
            // No usable rate in the file: the calculator starts without conversion.
            return Settings.defaults();
        }
        return new Settings(rate, mode);
    }

    /**
     * Stores the settings in {@code data/settings.json}, writing a temporary file
     * first and renaming it over the real file afterwards.
     *
     * @param settings the settings to store; null stores the defaults
     * @return true when the file was written, false when the folder or the file
     *         could not be used (the calculator keeps working without persistence)
     */
    public boolean save(Settings settings) {
        Settings toStore = (settings == null) ? Settings.defaults() : settings;
        Path file = settingsFile();
        Path temp = null;
        try {
            Files.createDirectories(file.getParent());
            temp = Files.createTempFile(dataDir, SETTINGS_FILE_NAME, ".tmp");
            Files.write(temp, toJson(toStore).getBytes(StandardCharsets.UTF_8));
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException ex) {
                // Some file systems (and network shares) cannot rename atomically.
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException ex) {
            return false;
        } finally {
            deleteQuietly(temp);
        }
    }

    /** True when the settings file can be read (used by tests and diagnostics). */
    public boolean isSettingsFilePresent() {
        return Files.isReadable(settingsFile());
    }

    /** The settings file this repository works on ({@code data/settings.json}). */
    public Path settingsFile() {
        return dataDir.resolve(SETTINGS_FILE_NAME);
    }

    //</editor-fold>

    //<editor-fold desc="PARSING AND FORMATTING">

    /** Reads the numeric value of a JSON property (null when it is not there). */
    private BigDecimal parseNumber(String json, String key) {
        int label = json.indexOf('"' + key + '"');
        if (label < 0) {
            return null;
        }
        int colon = json.indexOf(':', label + key.length() + 2);
        if (colon < 0) {
            return null;
        }
        int start = colon + 1;
        while (start < json.length() && isJsonGap(json.charAt(start))) {
            start++;
        }
        int end = start;
        while (end < json.length() && isNumberChar(json.charAt(end))) {
            end++;
        }
        if (end == start) {
            return null;
        }
        try {
            return new BigDecimal(json.substring(start, end));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /** Reads the rate stored in the file (null when it is missing or malformed). */
    private BigDecimal parseRate(String json) {
        BigDecimal rate = parseNumber(json, "rate");
        if (rate == null) {
            return null;
        }
        return rate.setScale(4, RoundingMode.HALF_UP);
    }

    /** Reads the currency mode stored in the file (LOCAL when it is not "EURO"). */
    private CurrencyConverter.Mode parseMode(String json) {
        int label = json.indexOf("\"mode\"");
        if (label < 0) {
            return CurrencyConverter.Mode.LOCAL;
        }
        int open = json.indexOf('"', label + 6);
        int close = (open < 0) ? -1 : json.indexOf('"', open + 1);
        if (close < 0) {
            return CurrencyConverter.Mode.LOCAL;
        }
        String stored = json.substring(open + 1, close).trim().toUpperCase(java.util.Locale.ROOT);
        if (CurrencyConverter.Mode.EURO.name().equals(stored)) {
            return CurrencyConverter.Mode.EURO;
        }
        return CurrencyConverter.Mode.LOCAL;
    }

    /** Builds the one-line JSON text written to the settings file. */
    private String toJson(Settings settings) {
        BigDecimal rate = settings.getRate();
        if (rate == null || rate.signum() == 0) {
            // No rate: the mode cannot do anything, so nothing is stored.
            return "{ \"mode\": \"LOCAL\" }";
        }
        String plain = rate.setScale(4, RoundingMode.HALF_UP).toPlainString();
        return "{ \"rate\": " + plain + ", \"mode\": \"" + settings.getMode().name() + "\" }";
    }

    /** True for the characters that may sit between a JSON key and its value. */
    private boolean isJsonGap(char c) {
        return c == ' ' || c == '\t' || c == '\r' || c == '\n' || c == ',' || c == '{' || c == '}';
    }

    /** True for the characters a JSON number is made of (including the sign). */
    private boolean isNumberChar(char c) {
        return (c >= '0' && c <= '9') || c == '.' || c == '-' || c == '+' || c == 'e' || c == 'E';
    }

    //</editor-fold>

    //<editor-fold desc="FILE ACCESS HELPERS">

    /** Deletes a temporary file, ignoring any failure (it is only a copy). */
    private void deleteQuietly(Path file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            // The temporary copy is left behind: it is harmless and never read.
        }
    }

    //</editor-fold>
}
