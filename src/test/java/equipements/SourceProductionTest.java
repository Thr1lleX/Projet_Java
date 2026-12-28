package equipements;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.ZoneReseau;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests de la méthode template {@link SourceProduction#produireEnergie}. */
class SourceProductionTest {

    private static final double DELTA = 1e-9;
    private static final LocalDateTime INSTANT = LocalDateTime.of(2026, 6, 21, 12, 0);

    /** Sous-classe de test : renvoie une puissance brute choisie par le test. */
    private static final class SourceFixe extends SourceProduction {
        private final double puissanceBrute;

        SourceFixe(double puissanceNominale, double puissanceBrute) {
            super("source de test", zone(), puissanceNominale);
            this.puissanceBrute = puissanceBrute;
        }

        @Override
        protected double puissanceKw(LocalDateTime instant) {
            return puissanceBrute;
        }
    }

    private static ZoneReseau zone() {
        return new ZoneReseau(1000, 0.01, new ConditionsEnvironnementales(0, 0, 15));
    }

    @Test
    @DisplayName("Une puissance brute négative est ramenée à 0")
    void puissanceNegativeRameneeAZero() {
        assertEquals(0.0, new SourceFixe(10, -5).produireEnergie(INSTANT), DELTA);
    }

    @Test
    @DisplayName("Une puissance brute supérieure à la capacité est plafonnée")
    void puissancePlafonneeALaCapacite() {
        assertEquals(10.0, new SourceFixe(10, 25).produireEnergie(INSTANT), DELTA);
    }

    @Test
    @DisplayName("Une puissance brute dans [0 ; capacité] est convertie telle quelle (× 1 h)")
    void puissanceIntermediaireInchangee() {
        assertEquals(4.0, new SourceFixe(10, 4).produireEnergie(INSTANT), DELTA);
    }

    @Test
    @DisplayName("La capacité de production est la puissance nominale")
    void capaciteEgalePuissanceNominale() {
        assertEquals(10.0, new SourceFixe(10, 0).capaciteProduction(), DELTA);
    }

    @Test
    @DisplayName("Le constructeur refuse une puissance nominale nulle ou négative")
    void constructeurRefusePuissanceNominaleInvalide() {
        assertThrows(IllegalArgumentException.class, () -> new SourceFixe(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new SourceFixe(-1, 0));
    }
}
