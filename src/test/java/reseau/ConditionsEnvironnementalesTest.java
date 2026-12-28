package reseau;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests de {@link ConditionsEnvironnementales} : lecture, évolution et valeurs refusées. */
class ConditionsEnvironnementalesTest {

    private static final double DELTA = 1e-9;

    private final ConditionsEnvironnementales conditions = new ConditionsEnvironnementales(800, 6, 20);

    @Test
    @DisplayName("Les conditions sont lues puis modifiées au fil de la simulation")
    void lectureEtEvolution() {
        assertEquals(800.0, conditions.getEnsoleillement(), DELTA);
        assertEquals(6.0, conditions.getVitesseVent(), DELTA);
        assertEquals(20.0, conditions.getTemperature(), DELTA);

        conditions.setEnsoleillement(0);
        conditions.setVitesseVent(0);
        conditions.setTemperature(-5);
        assertEquals(0.0, conditions.getEnsoleillement(), DELTA);
        assertEquals(0.0, conditions.getVitesseVent(), DELTA);
        assertEquals(-5.0, conditions.getTemperature(), DELTA);
    }

    @Test
    @DisplayName("Ensoleillement ou vent négatif : refusé à la création comme à la modification")
    void valeursNegativesRefusees() {
        assertThrows(IllegalArgumentException.class, () -> new ConditionsEnvironnementales(-1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new ConditionsEnvironnementales(0, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> conditions.setEnsoleillement(-1));
        assertThrows(IllegalArgumentException.class, () -> conditions.setVitesseVent(-1));
        assertEquals(800.0, conditions.getEnsoleillement(), DELTA);
        assertEquals(6.0, conditions.getVitesseVent(), DELTA);
    }
}
