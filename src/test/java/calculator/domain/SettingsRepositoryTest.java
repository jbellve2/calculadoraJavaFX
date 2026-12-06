package calculator.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Headless unit tests for {@link SettingsRepository}: the settings file is read
 * and written through the repository only, a missing or damaged file answers
 * with the defaults and nothing is ever written outside the folder given to the
 * repository (every test works on its own temporary directory).
 */
class SettingsRepositoryTest {

    /** Folder owned by this test only, so no real data file is ever touched. */
    @TempDir
    Path folder;

    /** Lists the names of the files left in the data folder (for the atomic write). */
    private int countFiles() throws IOException {
        int count = 0;
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder)) {
            for (Path file : files) {
                count++;
            }
        }
        return count;
    }

    @Test
    void missingFileLoadsTheDefaults() {
        SettingsRepository repository = new SettingsRepository(folder);
        assertFalse(repository.isSettingsFilePresent());
        Settings loaded = repository.load();
        assertEquals(0, loaded.getRate().compareTo(BigDecimal.ZERO));
        assertEquals(CurrencyConverter.Mode.LOCAL, loaded.getMode());
    }

    @Test
    void damagedFileLoadsTheDefaults() throws IOException {
        Files.write(folder.resolve("settings.json"), "{ rate: 161.386, mode = EURO".getBytes(StandardCharsets.UTF_8));
        SettingsRepository repository = new SettingsRepository(folder);
        Settings loaded = repository.load();
        // A file that cannot be parsed is treated as if it were not there at all.
        assertEquals(0, loaded.getRate().compareTo(BigDecimal.ZERO));
        assertEquals(CurrencyConverter.Mode.LOCAL, loaded.getMode());
    }

    @Test
    void settingsSurviveARoundTrip() {
        SettingsRepository repository = new SettingsRepository(folder);
        assertTrue(repository.save(new Settings(new BigDecimal("161.386"), CurrencyConverter.Mode.EURO)));
        // A second repository on the same folder reads exactly what was stored.
        Settings loaded = new SettingsRepository(folder).load();
        assertEquals(new BigDecimal("161.3860"), loaded.getRate());
        assertEquals(CurrencyConverter.Mode.EURO, loaded.getMode());
    }

    @Test
    void writingLeavesOnlyTheSettingsFileBehind() throws IOException {
        SettingsRepository repository = new SettingsRepository(folder);
        assertTrue(repository.save(new Settings(new BigDecimal("161.386"), CurrencyConverter.Mode.EURO)));
        assertTrue(repository.save(new Settings(new BigDecimal("1.25"), CurrencyConverter.Mode.LOCAL)));
        // The atomic write renames its temporary copy over the real file, so the
        // temporary file never stays behind in the data folder.
        assertEquals(1, countFiles());
        assertTrue(Files.isRegularFile(folder.resolve("settings.json")));
    }

    @Test
    void settingsCanBeStoredWithoutAFolder() {
        // A data folder that does not exist yet is created on the first write.
        SettingsRepository repository = new SettingsRepository(folder.resolve("data"));
        assertTrue(repository.save(new Settings(new BigDecimal("161.386"), CurrencyConverter.Mode.EURO)));
        assertEquals(new BigDecimal("161.3860"), repository.load().getRate());
    }

    @Test
    void aRateOfZeroIsStoredAsNoRateAtAll() {
        SettingsRepository repository = new SettingsRepository(folder);
        assertTrue(repository.save(Settings.defaults()));
        // Nothing useful was stored, so the next start still shows the defaults.
        assertEquals(0, repository.load().getRate().compareTo(BigDecimal.ZERO));
        assertEquals(CurrencyConverter.Mode.LOCAL, repository.load().getMode());
    }
}
