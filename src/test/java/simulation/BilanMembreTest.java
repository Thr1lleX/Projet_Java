package simulation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BilanMembreTest {

    private static final double DELTA = 1e-9;

    @Test
    void conserveLesFluxEtLeBilanRestant() {
        BilanMembre bilan = new BilanMembre(8.5, 3.0, 1.5, 0.25, 4.25);

        assertEquals(8.5, bilan.production(), DELTA);
        assertEquals(3.0, bilan.consommation(), DELTA);
        assertEquals(1.5, bilan.charge(), DELTA);
        assertEquals(0.25, bilan.decharge(), DELTA);
        assertEquals(4.25, bilan.bilanRestant(), DELTA);
    }

    @Test
    void accepteLesEnergiesNullesEtUnBilanRestantNegatif() {
        BilanMembre bilan = new BilanMembre(0, 2, 0, 0, -2);

        assertEquals(0, bilan.production(), DELTA);
        assertEquals(-2, bilan.bilanRestant(), DELTA);
    }

    @Test
    void refuseChaqueFluxEnergetiqueNegatif() {
        assertThrows(IllegalArgumentException.class, () -> new BilanMembre(-1, 0, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new BilanMembre(0, -1, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new BilanMembre(0, 0, -1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new BilanMembre(0, 0, 0, -1, 0));
    }

    @Test
    void refuseLesFluxNonFinisEtLeBilanRestantNonFini() {
        double[] nonFinis = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (double invalide : nonFinis) {
            assertThrows(IllegalArgumentException.class,
                    () -> new BilanMembre(invalide, 0, 0, 0, 0));
            assertThrows(IllegalArgumentException.class,
                    () -> new BilanMembre(0, invalide, 0, 0, 0));
            assertThrows(IllegalArgumentException.class,
                    () -> new BilanMembre(0, 0, invalide, 0, 0));
            assertThrows(IllegalArgumentException.class,
                    () -> new BilanMembre(0, 0, 0, invalide, 0));
            assertThrows(IllegalArgumentException.class,
                    () -> new BilanMembre(0, 0, 0, 0, invalide));
        }
    }
}
