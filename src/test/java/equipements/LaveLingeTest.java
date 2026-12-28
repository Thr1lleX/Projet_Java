package equipements;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.ZoneReseau;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests de {@link LaveLinge}. Unité de test : 2 kW, cycle de 1 h 30. */
class LaveLingeTest {

    private static final double DELTA = 1e-9;
    private static final double P = 2;
    private static final double DUREE = 1.5;
    private static final LocalDateTime H20 = LocalDateTime.of(2026, 1, 15, 20, 0);
    private static final LocalDateTime H21 = H20.plusHours(1);
    private static final LocalDateTime H22 = H20.plusHours(2);

    private ZoneReseau zone;
    private LaveLinge laveLinge;

    @BeforeEach
    void setUp() {
        zone = new ZoneReseau(1000, 0.01, new ConditionsEnvironnementales(0, 0, 15));
        laveLinge = new LaveLinge("Lave-linge", zone, P, DUREE);
    }

    @Test
    @DisplayName("Sans cycle : consommation et besoin nuls")
    void sansCycle() {
        assertEquals(0.0, laveLinge.consommerEnergie(H20), DELTA);
        assertEquals(0.0, laveLinge.besoinEnergie(), DELTA);
    }

    @Test
    @DisplayName("Cycle de 1 h 30 : la première heure consomme la puissance pleine")
    void premiereHeurePleine() {
        laveLinge.activer();
        assertEquals(P, laveLinge.consommerEnergie(H20), DELTA);
        assertTrue(laveLinge.estActif());
    }

    @Test
    @DisplayName("Cycle de 1 h 30 : la deuxième heure n'est occupée qu'en partie")
    void deuxiemeHeurePartielle() {
        laveLinge.activer();
        laveLinge.consommerEnergie(H20);
        double attendu = 1;
        assertEquals(attendu, laveLinge.consommerEnergie(H21), DELTA);
    }

    @Test
    @DisplayName("Fin de cycle : l'appareil s'arrête et ne consomme plus")
    void finDeCycle() {
        laveLinge.activer();
        laveLinge.consommerEnergie(H20);
        laveLinge.consommerEnergie(H21);
        assertFalse(laveLinge.estActif());
        assertEquals(0.0, laveLinge.consommerEnergie(H22), DELTA);
        assertEquals(0.0, laveLinge.besoinEnergie(), DELTA);
    }

    @Test
    @DisplayName("Un cycle d'une durée entière se termine sur une heure pleine")
    void cycleDureeEntiere() {
        LaveLinge cycle2h = new LaveLinge("Lave-linge 2 h", zone, P, 2);
        cycle2h.activer();
        assertEquals(P, cycle2h.consommerEnergie(H20), DELTA);
        assertEquals(P, cycle2h.consommerEnergie(H21), DELTA);
        assertFalse(cycle2h.estActif());
    }

    @Test
    @DisplayName("Besoin d'un cycle programmé mais pas encore démarré")
    void besoinCycleProgramme() {
        laveLinge.programmerCycle(H21, H22);
        double attendu = 3;
        assertEquals(attendu, laveLinge.besoinEnergie(), DELTA);
    }

    @Test
    @DisplayName("Besoin après une heure de cycle : ce qui reste à faire")
    void besoinEnCoursDeCycle() {
        laveLinge.activer();
        laveLinge.consommerEnergie(H20);
        double attendu = 1;
        assertEquals(attendu, laveLinge.besoinEnergie(), DELTA);
    }

    @Test
    @DisplayName("Pause : après desactiver puis activer, le cycle reprend où il en était")
    void repriseApresPause() {
        laveLinge.activer();
        laveLinge.consommerEnergie(H20);
        laveLinge.desactiver();
        assertEquals(0.0, laveLinge.consommerEnergie(H21), DELTA);
        laveLinge.activer();
        double attendu = 1;
        assertEquals(attendu, laveLinge.consommerEnergie(H22), DELTA);
    }

    @Test
    @DisplayName("Démarrage programmé : démarre à l'instant prévu")
    void demarrageProgramme() {
        laveLinge.programmerCycle(H21, H22);
        assertEquals(0.0, laveLinge.consommerEnergie(H20), DELTA);
        assertEquals(P, laveLinge.consommerEnergie(H21), DELTA);
        assertTrue(laveLinge.estActif());
    }

    @Test
    @DisplayName("Durée de cycle nulle ou négative : refusée")
    void dureeInvalide() {
        assertThrows(IllegalArgumentException.class, () -> new LaveLinge("LL", zone, P, 0));
        assertThrows(IllegalArgumentException.class, () -> new LaveLinge("LL", zone, P, -1));
    }
}
