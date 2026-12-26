package equipements;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.ZoneReseau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests de {@link Batterie} : construction et comportement hérité de {@link Stockage}. */
class BatterieTest {

    private static final double DELTA = 1e-9;

    private static ZoneReseau zone() {
        return new ZoneReseau(1000, 0.01, new ConditionsEnvironnementales(0, 0, 15));
    }

    @Test
    @DisplayName("Une batterie est un équipement de stockage, créé vide")
    void construction() {
        Batterie b = new Batterie("Batterie", zone(), 13.5, 0.001, 5, 0.9);
        assertInstanceOf(Stockage.class, b);
        assertEquals(13.5, b.getCapacite(), DELTA);
        assertEquals(0.0, b.niveauStock(), DELTA);
    }

    @Test
    @DisplayName("Elle hérite de la charge et de la décharge de Stockage")
    void comportementHerite() {
        Batterie b = new Batterie("Batterie", zone(), 10, 0, 5, 1);
        assertEquals(5.0, b.stocker(5), DELTA);
        assertEquals(3.0, b.destocker(3), DELTA);
        assertEquals(2.0, b.niveauStock(), DELTA);
    }

    @Test
    @DisplayName("Le constructeur applique les contrôles de Stockage")
    void constructeurRefuseParametresInvalides() {
        assertThrows(IllegalArgumentException.class, () -> new Batterie("B", zone(), 0, 0, 5, 1));
        assertThrows(IllegalArgumentException.class, () -> new Batterie("B", zone(), 10, 0, 5, 0));
    }
}
