package equipements;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.ZoneReseau;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de {@link VehiculeElectriqueV2G}.
 * Véhicule de test : batterie de 60 kWh, sans usure, borne de 7 kW, réserve de
 * 20 kWh.
 */
class VehiculeElectriqueV2GTest {

    private static final double DELTA = 1e-9;
    private static final LocalDateTime SOIR = LocalDateTime.of(2026, 3, 9, 19, 0);
    private static final LocalDateTime DEPART = LocalDateTime.of(2026, 3, 10, 8, 0);

    private static ZoneReseau zone() {
        return new ZoneReseau(1000, 0.01, new ConditionsEnvironnementales(0, 0, 15));
    }

    /** Véhicule de test avec le rendement donné. */
    private static VehiculeElectriqueV2G vehicule(double rendement) {
        return new VehiculeElectriqueV2G("VE", zone(), 60, 0, 7, rendement, 20);
    }

    /** Branche le véhicule et le charge pendant {@code heures} heures. */
    private static void charger(VehiculeElectriqueV2G ve, int heures) {
        ve.activer();
        for (int h = 0; h < heures; h++) {
            ve.consommerEnergie(SOIR.plusHours(h));
        }
    }

    // --- Création ---

    @Test
    @DisplayName("À la création : débranché, sans départ programmé, batterie vide")
    void etatInitial() {
        VehiculeElectriqueV2G ve = vehicule(1);
        assertFalse(ve.estActif());
        assertNull(ve.getInstantProgramme());
        assertEquals(0.0, ve.getEtatCharge(), DELTA);
        assertEquals(20.0, ve.getReserveMin(), DELTA);
        assertEquals(7.0, ve.capaciteProduction(), DELTA);
    }

    @Test
    @DisplayName("Le constructeur refuse une réserve hors de [0 ; capacité]")
    void reserveInvalide() {
        assertThrows(IllegalArgumentException.class,
                () -> new VehiculeElectriqueV2G("VE", zone(), 60, 0, 7, 1, -1));
        assertThrows(IllegalArgumentException.class,
                () -> new VehiculeElectriqueV2G("VE", zone(), 60, 0, 7, 1, 61));
        assertDoesNotThrow(() -> new VehiculeElectriqueV2G("VE", zone(), 60, 0, 7, 1, 60));
    }

    // --- Branchement ---

    @Test
    @DisplayName("Débranché : ni charge ni injection")
    void debrancheNiChargeNiInjection() {
        VehiculeElectriqueV2G ve = vehicule(1);
        assertEquals(0.0, ve.consommerEnergie(SOIR), DELTA);
        assertEquals(0.0, ve.produireEnergie(SOIR), DELTA);
    }

    @Test
    @DisplayName("Branché : la charge est limitée par la puissance de la borne (7 kW sur 1 h)")
    void chargeLimiteeParLaPuissance() {
        VehiculeElectriqueV2G ve = vehicule(1);
        ve.activer();
        assertEquals(7.0, ve.consommerEnergie(SOIR), DELTA);
        assertEquals(7.0, ve.getEtatCharge(), DELTA);
    }

    // --- Besoins côté réseau ---

    @Test
    @DisplayName("besoinEnergie est exprimé côté réseau (rendement 0,9, batterie vide)")
    void besoinEnergieCoteReseau() {
        double attendu = 60 / 0.9;
        assertEquals(attendu, vehicule(0.9).besoinEnergie(), 1e-6);
    }

    @Test
    @DisplayName("besoinReserve est exprimé côté réseau (rendement 0,9, batterie vide)")
    void besoinReserveCoteReseau() {
        double attendu = 20 / .9;
        assertEquals(attendu, vehicule(0.9).besoinReserve(), 1e-6);
    }

    @Test
    @DisplayName("besoinReserve vaut 0 une fois la réserve atteinte")
    void besoinReserveNulAuDessusDeLaReserve() {
        VehiculeElectriqueV2G ve = vehicule(1);
        charger(ve, 3); // 21 kWh
        assertEquals(0.0, ve.besoinReserve(), DELTA);
    }

    // --- Injection ---

    @Test
    @DisplayName("Sous la réserve : aucune injection")
    void sousLaReserveAucuneInjection() {
        VehiculeElectriqueV2G ve = vehicule(1);
        charger(ve, 1); // 7 kWh
        assertEquals(0.0, ve.produireEnergie(SOIR.plusHours(2)), DELTA);
    }

    @Test
    @DisplayName("L'injection s'arrête à la réserve minimale")
    void injectionLimiteeParLaReserve() {
        VehiculeElectriqueV2G ve = vehicule(1);
        charger(ve, 3); // 21 kWh
        double attendu = 1;
        assertEquals(attendu, ve.produireEnergie(SOIR.plusHours(4)), DELTA);
        assertEquals(20.0, ve.getEtatCharge(), DELTA);
    }

    @Test
    @DisplayName("L'injection est limitée par la puissance de la borne")
    void injectionLimiteeParLaPuissance() {
        VehiculeElectriqueV2G ve = vehicule(1);
        charger(ve, 6); // 42 kWh
        assertEquals(7.0, ve.produireEnergie(SOIR.plusHours(7)), DELTA);
    }

    // --- Départ ---

    @Test
    @DisplayName("À l'heure de départ : débranché, l'heure de départ est effacée")
    void depart() {
        VehiculeElectriqueV2G ve = vehicule(1);
        ve.reprogrammer(DEPART);
        ve.activer();
        assertTrue(ve.consommerEnergie(DEPART.minusHours(1)) > 0);
        assertEquals(0.0, ve.consommerEnergie(DEPART), DELTA);
        assertFalse(ve.estActif());
        assertNull(ve.getInstantProgramme());
    }

    @Test
    @DisplayName("Le départ ne se déclenche qu'une fois : rebranché le soir, le véhicule charge")
    void departDeclenchementUnique() {
        VehiculeElectriqueV2G ve = vehicule(1);
        ve.reprogrammer(DEPART);
        ve.activer();
        ve.consommerEnergie(DEPART); // départ
        ve.activer(); // retour le soir
        assertTrue(ve.consommerEnergie(DEPART.plusHours(10)) > 0);
    }

    @Test
    @DisplayName("desactiver() n'efface pas l'heure de départ programmée")
    void desactiverConserveLeDepart() {
        VehiculeElectriqueV2G ve = vehicule(1);
        ve.reprogrammer(DEPART);
        ve.desactiver();
        assertNotNull(ve.getInstantProgramme());
    }

    @Test
    @DisplayName("reprogrammer(null) est refusé")
    void reprogrammerNullRefuse() {
        assertThrows(IllegalArgumentException.class, () -> vehicule(1).reprogrammer(null));
    }

    // --- Quantité limitée (rendement 0,8 : 5 h de charge = 28 kWh en batterie) ---

    @Test
    @DisplayName("injecter livre exactement la quantité demandée au réseau")
    void injecterLivreLaQuantiteDemandee() {
        VehiculeElectriqueV2G ve = vehicule(0.8);
        charger(ve, 5);
        assertEquals(2.0, ve.injecter(SOIR.plusHours(6), 2), DELTA);
        assertEquals(25.5, ve.getEtatCharge(), DELTA); // 28 - 2 / 0,8
    }

    @Test
    @DisplayName("injecter ne descend pas sous la réserve")
    void injecterRespecteLaReserve() {
        VehiculeElectriqueV2G ve = vehicule(0.8);
        charger(ve, 5);
        assertEquals(6.4, ve.injecter(SOIR.plusHours(6), 7), DELTA); // (28 - 20) × 0,8
        assertEquals(20.0, ve.getEtatCharge(), DELTA);
    }

    @Test
    @DisplayName("injecter sous la réserve : 0, sans exception")
    void injecterSousLaReserve() {
        VehiculeElectriqueV2G ve = vehicule(1);
        charger(ve, 1);
        assertEquals(0.0, ve.injecter(SOIR.plusHours(2), 2), DELTA);
        assertEquals(7.0, ve.getEtatCharge(), DELTA);
    }

    @Test
    @DisplayName("charger prend exactement la quantité proposée")
    void chargerPrendLaQuantiteProposee() {
        VehiculeElectriqueV2G ve = vehicule(0.8);
        ve.activer();
        assertEquals(2.0, ve.charger(SOIR, 2), DELTA);
        assertEquals(1.6, ve.getEtatCharge(), DELTA);
    }

    @Test
    @DisplayName("Débranché ou parti : ni charger ni injecter")
    void debrancheOuPartiNiChargerNiInjecter() {
        VehiculeElectriqueV2G ve = vehicule(1);
        charger(ve, 4); // 28 kWh
        ve.desactiver();
        assertEquals(0.0, ve.charger(SOIR.plusHours(5), 2), DELTA);
        assertEquals(0.0, ve.injecter(SOIR.plusHours(5), 2), DELTA);

        ve.activer();
        ve.reprogrammer(DEPART);
        assertEquals(0.0, ve.injecter(DEPART, 2), DELTA);
        assertFalse(ve.estActif());
    }
}
