package equipements;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.ZoneReseau;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests du modèle de marée de {@link Hydrolienne}.
 * Hydrolienne de test : 50 kW. Rappel du modèle : origine des temps le
 * 01/01/2026 à 0 h,
 * période de 12,42 h, P(t) = Pn × |sin(2π t / 12,42)|³.
 */
class HydrolienneTest {

    private static final double DELTA = 1e-9;
    private static final double PN = 50;
    /** Même valeur que la constante privée REFERENCE de Hydrolienne. */
    private static final LocalDateTime REFERENCE = LocalDateTime.of(2026, 1, 1, 0, 0);

    private Hydrolienne hydrolienne;

    @BeforeEach
    void setUp() {
        ZoneReseau zone = new ZoneReseau(1000, 0.01, new ConditionsEnvironnementales(0, 0, 15));
        hydrolienne = new Hydrolienne("Hydrolienne", zone, PN);
    }

    @Test
    @DisplayName("À l'instant de référence (étale), la production est nulle")
    void etaleALaReference() {
        assertEquals(0.0, hydrolienne.produireEnergie(REFERENCE), DELTA);
    }

    @Test
    @DisplayName("Au pic du courant, la production atteint la puissance nominale")
    void picDuCourant() {
        LocalDateTime pic = REFERENCE.plusSeconds(11178);
        assertEquals(PN, hydrolienne.produireEnergie(pic), 1e-3);
    }

    @Test
    @DisplayName("Courant inverse (une demi-période plus tard) : même production")
    void courantInverseMemeProduction() {
        LocalDateTime t = REFERENCE.plusHours(2);
        long demiPeriodeSecondes = 22356;
        assertEquals(hydrolienne.produireEnergie(t),
                hydrolienne.produireEnergie(t.plusSeconds(demiPeriodeSecondes)), 1e-3);
    }

    @Test
    @DisplayName("Pas de saut à minuit : la marée ne se remet pas à zéro")
    void continuiteAMinuit() {
        double avant = hydrolienne.produireEnergie(LocalDateTime.of(2026, 3, 10, 23, 59, 59));
        double apres = hydrolienne.produireEnergie(LocalDateTime.of(2026, 3, 11, 0, 0, 0));
        assertEquals(avant, apres, 0.01 * PN);
    }

    @Test
    @DisplayName("Sur 48 h, la production reste toujours entre 0 et la puissance nominale")
    void productionToujoursBornee() {
        for (int minutes = 0; minutes <= 48 * 60; minutes += 10) {
            double e = hydrolienne.produireEnergie(REFERENCE.plusMinutes(minutes));
            assertTrue(e >= 0 && e <= PN, "Hors bornes à t = " + minutes + " min : " + e);
        }
    }
}
