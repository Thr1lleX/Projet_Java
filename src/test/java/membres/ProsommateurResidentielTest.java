package membres;

import commun.JeuDeTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.Position;

import static commun.JeuDeTest.DELTA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests de {@link ProsommateurResidentiel} : découvert de 50 € et nombre d'occupants. */
class ProsommateurResidentielTest {

    private static ProsommateurResidentiel foyer(double solde, int nbOccupants) {
        return new ProsommateurResidentiel(new Position(0, 0), JeuDeTest.contratValide(), solde, nbOccupants);
    }

    @Test
    @DisplayName("Découvert autorisé jusqu'à -50 €")
    void decouvert() {
        assertEquals(-50.0, foyer(-50, 2).getSeuilDecouvert(), DELTA);
        assertThrows(IllegalArgumentException.class, () -> foyer(-50.01, 2));
    }

    @Test
    @DisplayName("Un foyer compte au moins un occupant")
    void occupants() {
        ProsommateurResidentiel foyer = foyer(0, 1);
        assertEquals(1, foyer.getNbOccupants());
        foyer.setNbOccupants(4);
        assertEquals(4, foyer.getNbOccupants());
        assertThrows(IllegalArgumentException.class, () -> foyer.setNbOccupants(0));
        assertThrows(IllegalArgumentException.class, () -> foyer(0, -1));
        assertEquals(4, foyer.getNbOccupants());
    }
}
