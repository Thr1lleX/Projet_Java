package equipements;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.ZoneReseau;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests de la méthode template {@link SourceConsommation#consommerEnergie}. */
class SourceConsommationTest {

    private static final double DELTA = 1e-9;
    private static final LocalDateTime INSTANT = LocalDateTime.of(2026, 1, 15, 8, 0);

    /** Sous-classe de test : appelle une puissance brute choisie par le test. */
    private static final class ConsoFixe extends SourceConsommation {
        private final double puissanceBrute;

        ConsoFixe(double puissanceConsommee, double puissanceBrute) {
            super("consommateur de test", zone(), puissanceConsommee);
            this.puissanceBrute = puissanceBrute;
        }

        @Override
        protected double puissanceKwConso(LocalDateTime instant) {
            return puissanceBrute;
        }

        @Override
        public double besoinEnergie() {
            return 0;
        }
    }

    private static ZoneReseau zone() {
        return new ZoneReseau(1000, 0.01, new ConditionsEnvironnementales(0, 0, 15));
    }

    @Test
    @DisplayName("Une puissance brute négative est ramenée à 0")
    void puissanceNegativeRameneeAZero() {
        assertEquals(0.0, new ConsoFixe(3, -2).consommerEnergie(INSTANT), DELTA);
    }

    @Test
    @DisplayName("Une puissance brute supérieure à la puissance maximale est plafonnée")
    void puissancePlafonnee() {
        assertEquals(3.0, new ConsoFixe(3, 10).consommerEnergie(INSTANT), DELTA);
    }

    @Test
    @DisplayName("Une puissance brute dans les bornes donne puissance × 1 h")
    void puissanceDansLesBornes() {
        assertEquals(1.5, new ConsoFixe(3, 1.5).consommerEnergie(INSTANT), DELTA);
    }

    @Test
    @DisplayName("Une puissance maximale nulle ou négative est refusée")
    void puissanceMaximaleInvalide() {
        assertThrows(IllegalArgumentException.class, () -> new ConsoFixe(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new ConsoFixe(-1, 1));
    }
}
