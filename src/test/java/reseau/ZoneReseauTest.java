package reseau;

import exceptions.DepassementCapaciteReseauException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static commun.JeuDeTest.MIDI;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de {@link ZoneReseau} : pertes selon la distance, capacité de transit et alertes.
 * Zone de test : 50 kWh par pas de temps, 10 % de pertes par km.
 */
class ZoneReseauTest {

    private static final double DELTA = 1e-9;

    private final ConditionsEnvironnementales conditions = new ConditionsEnvironnementales(800, 6, 20);
    private final ZoneReseau zone = new ZoneReseau(50, 0.1, conditions);

    @Test
    @DisplayName("À la création : paramètres conservés, aucune alerte")
    void etatInitial() {
        assertEquals(50.0, zone.getCapaciteMaxTransit(), DELTA);
        assertEquals(0.1, zone.getCoefPertes(), DELTA);
        assertSame(conditions, zone.getFacteursEnvironnementaux());
        assertTrue(zone.getAlertes().isEmpty());
    }

    @Test
    @DisplayName("Capacité nulle, coefficient hors de [0 ; 1] ou conditions absentes : refusés")
    void constructeurRefuseParametresInvalides() {
        assertThrows(IllegalArgumentException.class, () -> new ZoneReseau(0, 0.1, conditions));
        assertThrows(IllegalArgumentException.class, () -> new ZoneReseau(50, -0.1, conditions));
        assertThrows(IllegalArgumentException.class, () -> new ZoneReseau(50, 1.1, conditions));
        assertThrows(IllegalArgumentException.class, () -> new ZoneReseau(50, 0.1, null));
        // Les coefficients extrêmes 0 et 1 sont permis.
        assertDoesNotThrow(() -> new ZoneReseau(50, 0, conditions));
        assertDoesNotThrow(() -> new ZoneReseau(50, 1, conditions));
    }

    @Test
    @DisplayName("Pertes proportionnelles à la distance, plafonnées à 100 %")
    void pertes() {
        assertEquals(0.0, zone.calculerPertes(0), DELTA);
        assertEquals(0.3, zone.calculerPertes(3), DELTA);
        assertEquals(1.0, zone.calculerPertes(10), DELTA);
        assertEquals(1.0, zone.calculerPertes(25), DELTA);
        assertThrows(IllegalArgumentException.class, () -> zone.calculerPertes(-1));
    }

    @Test
    @DisplayName("Flux inférieur ou égal à la capacité : accepté, sans alerte")
    void fluxAccepte() {
        assertDoesNotThrow(() -> zone.verifierCapacite(49, MIDI));
        assertDoesNotThrow(() -> zone.verifierCapacite(50, MIDI));
        assertTrue(zone.getAlertes().isEmpty());
    }

    @Test
    @DisplayName("Flux supérieur à la capacité : exception détaillée et alerte de surcharge")
    void fluxRefuse() {
        DepassementCapaciteReseauException e = assertThrows(DepassementCapaciteReseauException.class,
                () -> zone.verifierCapacite(51, MIDI));
        assertEquals(51.0, e.getFlux(), DELTA);
        assertEquals(50.0, e.getCapaciteDisponible(), DELTA);

        assertEquals(1, zone.getAlertes().size());
        AlerteReseau alerte = zone.getAlertes().get(0);
        assertEquals(TypeAlerte.SURCHARGE, alerte.getType());
        assertEquals(51.0, alerte.getFluxConcerne(), DELTA);
        assertEquals(MIDI, alerte.getHorodatage());
    }

    @Test
    @DisplayName("Les flux d'un même instant se cumulent ; l'instant suivant repart de zéro")
    void capaciteCumulee() {
        zone.enregistrerFlux(30, MIDI);
        zone.enregistrerFlux(15, MIDI);
        assertEquals(5.0, zone.capaciteRestante(MIDI), DELTA);
        assertEquals(50.0, zone.capaciteRestante(MIDI.plusHours(1)), DELTA);
        assertThrows(IllegalArgumentException.class, () -> zone.enregistrerFlux(-1, MIDI));
    }

    @Test
    @DisplayName("Un arrondi de calcul ne provoque pas de fausse surcharge")
    void arrondiSansFausseSurcharge() {
        ZoneReseau petiteZone = new ZoneReseau(1, 0, conditions);
        petiteZone.enregistrerFlux(0.9, MIDI);
        assertDoesNotThrow(() -> petiteZone.verifierCapacite(0.1, MIDI)); // 1 - 0,9 = 0,0999...98
        assertTrue(petiteZone.getAlertes().isEmpty());
    }

    @Test
    @DisplayName("La liste des alertes n'est pas modifiable de l'extérieur")
    void alertesProtegees() {
        assertThrows(UnsupportedOperationException.class, () -> zone.getAlertes().add(null));
    }
}
