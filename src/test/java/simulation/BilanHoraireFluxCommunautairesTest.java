package simulation;

import commun.JeuDeTest;
import membres.MembreCommunaute;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Flux de la batterie communautaire et cohérence des totaux dans {@link BilanHoraire}. */
class BilanHoraireFluxCommunautairesTest {

    /** Bilan d'un ou plusieurs membres, avec les flux de la batterie communautaire. */
    private BilanHoraire bilan(double charge, double decharge, BilanMembre... bilans) {
        Map<MembreCommunaute, BilanMembre> parMembre = new LinkedHashMap<>();
        for (BilanMembre bilan : bilans) {
            parMembre.put(JeuDeTest.membre(0), bilan);
        }
        return new BilanHoraire(JeuDeTest.MIDI, parMembre, charge, decharge);
    }

    @Test
    void conserveLesFluxCommunautaires() {
        BilanHoraire charge = bilan(3, 0, new BilanMembre(3, 0, 0, 0, 0));
        BilanHoraire decharge = bilan(0, 2, new BilanMembre(0, 2, 0, 0, 0));

        assertEquals(3, charge.getChargeCommunautaire(), JeuDeTest.DELTA);
        assertEquals(0, charge.getDechargeCommunautaire(), JeuDeTest.DELTA);
        assertEquals(0, decharge.getChargeCommunautaire(), JeuDeTest.DELTA);
        assertEquals(2, decharge.getDechargeCommunautaire(), JeuDeTest.DELTA);
    }

    @Test
    void lesFluxValentZeroParDefaut() {
        BilanHoraire bilan = new BilanHoraire(JeuDeTest.MIDI, Map.of());

        assertEquals(0, bilan.getChargeCommunautaire(), JeuDeTest.DELTA);
        assertEquals(0, bilan.getDechargeCommunautaire(), JeuDeTest.DELTA);
    }

    @Test
    void refuseLesFluxNegatifsOuNonFinis() {
        for (double invalide : new double[] {-1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> bilan(invalide, 0));
            assertThrows(IllegalArgumentException.class, () -> bilan(0, invalide));
        }
    }

    @Test
    void accepteDesTotauxCoherentsAvecLaBatterieCommunautaire() {
        // A : 12 - 2 = 10, dont 4 vont à la batterie communautaire. B : 0 - 3 = -3.
        assertDoesNotThrow(() -> bilan(4, 0,
                new BilanMembre(12, 2, 0, 0, 6), new BilanMembre(0, 3, 0, 0, -3)));
    }

    @Test
    void refuseUnFluxCommunautaireAbsentDesBilansRestants() {
        assertThrows(IllegalArgumentException.class,
                () -> bilan(4, 0, new BilanMembre(12, 2, 0, 0, 10)));
        assertThrows(IllegalArgumentException.class,
                () -> bilan(0, 2, new BilanMembre(0, 3, 0, 0, -3)));
    }

    @Test
    void refuseUnBilanRestantQuiOublieLeStockageDuMembre() {
        assertThrows(IllegalArgumentException.class,
                () -> bilan(0, 0, new BilanMembre(5, 3, 1, 0, 2)));
        assertThrows(IllegalArgumentException.class,
                () -> bilan(0, 0, new BilanMembre(3, 5, 0, 1, -2)));
    }

    @Test
    void tolereLesArrondis() {
        // En double, 0.3 - 0.1 ne vaut pas exactement 0.2.
        assertDoesNotThrow(() -> bilan(0, 0, new BilanMembre(0.3, 0.1, 0, 0, 0.2)));
    }
}
