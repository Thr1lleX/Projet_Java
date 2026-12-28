package equipements;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.ZoneReseau;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests du pilotage commun de {@link ApplianceProgrammable} : programmation d'un cycle,
 * démarrage programmé et décalage selon le prix.
 */
class ApplianceProgrammableTest {

    private static final double DELTA = 1e-9;
    private static final double P = 2;
    private static final LocalDateTime H20 = LocalDateTime.of(2026, 1, 15, 20, 0);
    private static final LocalDateTime H21 = H20.plusHours(1);
    private static final LocalDateTime H22 = H20.plusHours(2);
    private static final LocalDateTime H23 = H20.plusHours(3);
    private static final double PRIX_HAUT = 0.30;
    private static final double SEUIL = 0.20;

    /** Sous-classe de test : consomme sa puissance maximale quand elle est active. */
    private static final class ApplianceFixe extends ApplianceProgrammable {
        ApplianceFixe() {
            super("appareil de test",
                    new ZoneReseau(1000, 0.01, new ConditionsEnvironnementales(0, 0, 15)), P);
        }

        @Override
        protected double puissanceKwConso(LocalDateTime instant) {
            demarrageProgramme(instant);
            return estActif() ? getPuissanceConsommee() : 0;
        }

        @Override
        public double besoinEnergie() {
            return 0;
        }
    }

    private ApplianceFixe appareil;

    @BeforeEach
    void setUp() {
        appareil = new ApplianceFixe();
    }

    // --- État et pilotage direct

    @Test
    @DisplayName("À la création : arrêté, sans programmation")
    void etatInitial() {
        assertFalse(appareil.estActif());
        assertNull(appareil.getInstantProgramme());
        assertEquals(0.0, appareil.consommerEnergie(H20), DELTA);
    }

    @Test
    @DisplayName("activer puis desactiver")
    void activerDesactiver() {
        appareil.activer();
        assertTrue(appareil.estActif());
        appareil.desactiver();
        assertFalse(appareil.estActif());
    }

    @Test
    @DisplayName("reprogrammer(null) est refusé")
    void reprogrammerNull() {
        assertThrows(IllegalArgumentException.class, () -> appareil.reprogrammer(null));
    }

    // --- programmerCycle

    @Test
    @DisplayName("programmerCycle fixe l'instant de démarrage")
    void programmerCycleFixeLeDemarrage() {
        appareil.programmerCycle(H20, H22);
        assertEquals(H20, appareil.getInstantProgramme());
        assertFalse(appareil.estActif());
    }

    @Test
    @DisplayName("programmerCycle refuse un argument null")
    void programmerCycleNull() {
        assertThrows(IllegalArgumentException.class, () -> appareil.programmerCycle(null, H22));
        assertThrows(IllegalArgumentException.class, () -> appareil.programmerCycle(H20, null));
    }

    @Test
    @DisplayName("programmerCycle refuse une heure limite avant le début souhaité")
    void heureLimiteAvantDebut() {
        assertThrows(IllegalArgumentException.class, () -> appareil.programmerCycle(H22, H20));
    }

    @Test
    @DisplayName("programmerCycle accepte une heure limite égale au début souhaité")
    void heureLimiteEgaleAuDebut() {
        appareil.programmerCycle(H20, H20);
        assertEquals(H20, appareil.getInstantProgramme());
    }

    // --- Démarrage programmé

    @Test
    @DisplayName("Avant l'instant programmé : toujours arrêté")
    void avantInstantProgramme() {
        appareil.programmerCycle(H21, H23);
        assertEquals(0.0, appareil.consommerEnergie(H20), DELTA);
        assertFalse(appareil.estActif());
    }

    @Test
    @DisplayName("À l'instant programmé : démarre, et la programmation est effacée")
    void aLInstantProgramme() {
        appareil.programmerCycle(H21, H23);
        assertEquals(P, appareil.consommerEnergie(H21), DELTA);
        assertTrue(appareil.estActif());
        assertNull(appareil.getInstantProgramme());
    }

    @Test
    @DisplayName("Déclenchement unique : arrêté après le démarrage, il ne redémarre pas seul")
    void declenchementUnique() {
        appareil.programmerCycle(H21, H23);
        appareil.consommerEnergie(H21);
        appareil.desactiver();
        assertEquals(0.0, appareil.consommerEnergie(H22), DELTA);
        assertFalse(appareil.estActif());
    }

    // --- decalerSelonPrix

    @Test
    @DisplayName("Prix au-dessus du seuil et créneau avant l'heure limite : décalé")
    void decalageAccepte() {
        appareil.programmerCycle(H20, H23);
        assertTrue(appareil.decalerSelonPrix(PRIX_HAUT, SEUIL, H22));
        assertEquals(H22, appareil.getInstantProgramme());
    }

    @Test
    @DisplayName("Créneau égal à l'heure limite : décalé")
    void decalageALHeureLimite() {
        appareil.programmerCycle(H20, H23);
        assertTrue(appareil.decalerSelonPrix(PRIX_HAUT, SEUIL, H23));
        assertEquals(H23, appareil.getInstantProgramme());
    }

    @Test
    @DisplayName("Créneau après l'heure limite : refusé, programmation inchangée")
    void creneauApresHeureLimite() {
        appareil.programmerCycle(H20, H22);
        assertFalse(appareil.decalerSelonPrix(PRIX_HAUT, SEUIL, H23));
        assertEquals(H20, appareil.getInstantProgramme());
    }

    @Test
    @DisplayName("Prix égal ou inférieur au seuil : pas de décalage")
    void prixSousLeSeuil() {
        appareil.programmerCycle(H20, H23);
        assertFalse(appareil.decalerSelonPrix(SEUIL, SEUIL, H22));
        assertFalse(appareil.decalerSelonPrix(0.10, SEUIL, H22));
        assertEquals(H20, appareil.getInstantProgramme());
    }

    @Test
    @DisplayName("Créneau proposé null : pas de décalage")
    void creneauNull() {
        appareil.programmerCycle(H20, H23);
        assertFalse(appareil.decalerSelonPrix(PRIX_HAUT, SEUIL, null));
        assertEquals(H20, appareil.getInstantProgramme());
    }

    @Test
    @DisplayName("Sans cycle programmé (pas d'heure limite) : jamais décalé")
    void sansHeureLimite() {
        assertFalse(appareil.decalerSelonPrix(PRIX_HAUT, SEUIL, H22));
        assertNull(appareil.getInstantProgramme());
    }

    @Test
    @DisplayName("Après le démarrage, l'heure limite est effacée : plus de décalage")
    void heureLimiteEffaceeAuDemarrage() {
        appareil.programmerCycle(H20, H23);
        appareil.consommerEnergie(H20);
        assertFalse(appareil.decalerSelonPrix(PRIX_HAUT, SEUIL, H22));
        assertNull(appareil.getInstantProgramme());
    }
}
