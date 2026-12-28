package equipements;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.ZoneReseau;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests du modèle de {@link Stockage} : puissance maximale, rendement
 * (quantités côté
 * réseau), cycles équivalents complets et usure.
 */
class StockageTest {

    private static final double DELTA = 1e-9;

    /** Sous-classe de test : Stockage est abstraite. */
    private static final class StockageDeTest extends Stockage {
        StockageDeTest(double capacite, double tauxDegradation, double puissanceMax, double rendement) {
            super("stockage de test", zone(), capacite, tauxDegradation, puissanceMax, rendement);
        }
    }

    private static ZoneReseau zone() {
        return new ZoneReseau(1000, 0.01, new ConditionsEnvironnementales(0, 0, 15));
    }

    // --- Création ---

    @Test
    @DisplayName("À la création : vide, neuve, capacité effective = capacité nominale")
    void etatInitial() {
        StockageDeTest s = new StockageDeTest(10, 0.1, 5, 0.8);
        assertEquals(0.0, s.getEtatCharge(), DELTA);
        assertEquals(0.0, s.niveauStock(), DELTA);
        assertEquals(0, s.getNbCycles());
        assertEquals(10.0, s.getCapaciteEffective(), DELTA);
        assertEquals(5.0, s.getPuissanceMax(), DELTA);
        assertEquals(0.8, s.getRendement(), DELTA);
        assertEquals(0.1, s.getTauxDegradation(), DELTA);
        assertEquals(10.0, s.getCapacite(), DELTA);
    }

    @Test
    @DisplayName("Le constructeur refuse les paramètres hors limites")
    void constructeurRefuseParametresInvalides() {
        assertThrows(IllegalArgumentException.class, () -> new StockageDeTest(0, 0.1, 5, 0.8));
        assertThrows(IllegalArgumentException.class, () -> new StockageDeTest(10, -0.1, 5, 0.8));
        assertThrows(IllegalArgumentException.class, () -> new StockageDeTest(10, 1.1, 5, 0.8));
        assertThrows(IllegalArgumentException.class, () -> new StockageDeTest(10, 0.1, 0, 0.8));
        assertThrows(IllegalArgumentException.class, () -> new StockageDeTest(10, 0.1, 5, 0));
        assertThrows(IllegalArgumentException.class, () -> new StockageDeTest(10, 0.1, 5, 1.1));
    }

    @Test
    @DisplayName("Une quantité négative est refusée, en charge comme en décharge")
    void quantiteNegativeRefusee() {
        StockageDeTest s = new StockageDeTest(10, 0, 5, 1);
        assertThrows(IllegalArgumentException.class, () -> s.stocker(-1));
        assertThrows(IllegalArgumentException.class, () -> s.destocker(-1));
    }

    // --- Charge ---

    @Test
    @DisplayName("Charge limitée par la puissance maximale (5 kW sur 1 h)")
    void chargeLimiteeParLaPuissance() {
        StockageDeTest s = new StockageDeTest(10, 0, 5, 1);
        assertEquals(5.0, s.stocker(8), DELTA);
        assertEquals(5.0, s.getEtatCharge(), DELTA);
    }

    @Test
    @DisplayName("Batterie pleine : plus rien n'est accepté")
    void batteriePleine() {
        StockageDeTest s = new StockageDeTest(10, 0, 20, 1);
        assertEquals(10.0, s.stocker(10), DELTA);
        assertEquals(0.0, s.stocker(3), DELTA);
        assertEquals(10.0, s.getEtatCharge(), DELTA);
    }

    @Test
    @DisplayName("Rendement à la charge : on prend 5 kWh au réseau, la batterie gagne moins")
    void rendementALaCharge() {
        StockageDeTest s = new StockageDeTest(10, 0, 20, 0.8);
        assertEquals(5.0, s.stocker(5), DELTA); // énergie prise au réseau
        double etatAttendu = 4;
        assertEquals(etatAttendu, s.getEtatCharge(), DELTA);
    }

    @Test
    @DisplayName("Place restante et rendement : la batterie se remplit exactement")
    void placeRestanteAvecRendement() {
        StockageDeTest s = new StockageDeTest(10, 0, 20, 0.8);
        double accepteeAttendue = 12.5;
        assertEquals(accepteeAttendue, s.stocker(20), DELTA);
        assertEquals(10.0, s.getEtatCharge(), DELTA);
    }

    // --- Décharge ---

    @Test
    @DisplayName("Batterie vide : rien n'est livré")
    void batterieVide() {
        StockageDeTest s = new StockageDeTest(10, 0, 5, 1);
        assertEquals(0.0, s.destocker(3), DELTA);
    }

    @Test
    @DisplayName("Décharge limitée par la puissance maximale (5 kW sur 1 h)")
    void dechargeLimiteeParLaPuissance() {
        StockageDeTest s = new StockageDeTest(10, 0, 5, 1);
        s.stocker(5);
        s.stocker(5);
        assertEquals(5.0, s.destocker(8), DELTA);
        assertEquals(5.0, s.getEtatCharge(), DELTA);
    }

    @Test
    @DisplayName("Rendement à la décharge : livrer 2 kWh au réseau en retire plus de la batterie")
    void rendementALaDecharge() {
        StockageDeTest s = new StockageDeTest(10, 0, 20, 0.8);
        s.stocker(5); // état de charge connu (cf. rendementALaCharge)
        assertEquals(2.0, s.destocker(2), DELTA);
        double etatAttendu = 1.5;
        assertEquals(etatAttendu, s.getEtatCharge(), DELTA);
    }

    @Test
    @DisplayName("Décharge limitée par ce que l'état de charge permet de livrer")
    void dechargeLimiteeParLEtatDeCharge() {
        StockageDeTest s = new StockageDeTest(10, 0, 20, 0.8);
        s.stocker(5);
        double livreeAttendue = 3.2;
        assertEquals(livreeAttendue, s.destocker(10), DELTA);
        assertEquals(0.0, s.getEtatCharge(), DELTA);
    }

    // --- Cycles et usure ---

    @Test
    @DisplayName("Une décharge complète compte un cycle")
    void dechargeCompleteUnCycle() {
        StockageDeTest s = new StockageDeTest(10, 0, 20, 1);
        s.stocker(10);
        s.destocker(10);
        assertEquals(1, s.getNbCycles());
    }

    @Test
    @DisplayName("Deux demi-décharges valent un cycle")
    void deuxDemiDechargesUnCycle() {
        StockageDeTest s = new StockageDeTest(10, 0, 20, 1);
        s.stocker(10);
        s.destocker(5);
        assertEquals(0, s.getNbCycles());
        s.stocker(5);
        s.destocker(5);
        assertEquals(1, s.getNbCycles());
    }

    @Test
    @DisplayName("Les cycles comptent l'énergie sortie de la batterie, pas celle livrée au réseau")
    void cyclesCotesBatterie() {
        StockageDeTest s = new StockageDeTest(10, 0, 20, 0.8);
        s.stocker(12.5); // remplit la batterie (10 kWh)
        s.destocker(8); // 8 kWh livrés = 10 kWh sortis de la batterie
        assertEquals(1, s.getNbCycles());
    }

    @Test
    @DisplayName("Usure : la capacité effective diminue après un cycle")
    void usureApresUnCycle() {
        StockageDeTest s = new StockageDeTest(10, 0.1, 20, 1);
        s.stocker(10);
        s.destocker(10);
        double capaciteAttendue = 9;
        assertEquals(capaciteAttendue, s.getCapaciteEffective(), DELTA);
    }

    @Test
    @DisplayName("Si la capacité effective passe sous l'état de charge, celui-ci y est ramené")
    void etatDeChargeRameneApresUsure() {
        StockageDeTest s = new StockageDeTest(10, 0.5, 20, 1);
        s.stocker(10);
        s.destocker(9.9); // cumul 9,9 kWh, pas encore de cycle
        s.stocker(9.9); // batterie de nouveau pleine (10 kWh)
        s.destocker(0.1); // cumul 10 kWh : 1 cycle
        double etatAttendu = 5;
        assertEquals(etatAttendu, s.getEtatCharge(), DELTA);
    }

    @Test
    @DisplayName("Batterie hors d'usage : pas de boucle infinie, plus rien n'est accepté")
    void batterieHorsDUsage() {
        StockageDeTest s = new StockageDeTest(10, 1, 20, 1);
        s.stocker(10);
        assertTimeoutPreemptively(Duration.ofSeconds(1), () -> s.destocker(10));
        assertEquals(0.0, s.getCapaciteEffective(), DELTA);
        assertEquals(0.0, s.stocker(5), DELTA);
    }
}
