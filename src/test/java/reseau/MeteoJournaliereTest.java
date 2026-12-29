package reseau;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** Journée type : 1000 W/m² à midi, vent de 4 m/s, 15 °C en moyenne, plus ou moins 5 °C. */
class MeteoJournaliereTest {

    private static final double DELTA = 1e-9;

    private final MeteoJournaliere meteo = new MeteoJournaliere(1000, 4, 15, 5);
    private final ConditionsEnvironnementales conditions = new ConditionsEnvironnementales(1, 1, 1);

    @ParameterizedTest
    @CsvSource({"0, 0", "3, 0", "6, 0", "8, 500", "12, 1000", "16, 500", "18, 0", "23, 0"})
    void leSoleilSuitLHeure(int heure, double attendu) {
        meteo.appliquer(LocalDateTime.of(2026, 6, 15, heure, 0), conditions);
        assertEquals(attendu, conditions.getEnsoleillement(), DELTA);
        assertEquals(4, conditions.getVitesseVent(), DELTA);
    }

    @ParameterizedTest
    @CsvSource({"3, 10", "9, 15", "15, 20", "21, 15"})
    void laTemperatureEstMaximaleA15Heures(int heure, double attendu) {
        meteo.appliquer(LocalDateTime.of(2026, 6, 15, heure, 0), conditions);
        assertEquals(attendu, conditions.getTemperature(), DELTA);
    }

    @Test
    void refuseLesParametresInvalides() {
        assertThrows(IllegalArgumentException.class, () -> new MeteoJournaliere(-1, 4, 15, 5));
        assertThrows(IllegalArgumentException.class, () -> new MeteoJournaliere(1000, -1, 15, 5));
        assertThrows(IllegalArgumentException.class, () -> new MeteoJournaliere(1000, 4, Double.NaN, 5));
        assertThrows(IllegalArgumentException.class, () -> new MeteoJournaliere(1000, 4, 15, -1));
        assertThrows(IllegalArgumentException.class, () -> meteo.appliquer(null, conditions));
        assertThrows(IllegalArgumentException.class,
                () -> meteo.appliquer(LocalDateTime.of(2026, 6, 15, 12, 0), null));
    }
}
