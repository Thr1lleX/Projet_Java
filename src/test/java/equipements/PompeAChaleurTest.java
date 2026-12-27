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

/**
 * Tests de {@link PompeAChaleur}. Unité de test : puissance maximale de 10 kW,
 * kLogement = 0,15 kW/K, consigne de 20 °C, COP de référence de 3 à 7 °C, a =
 * 0,1 /K.
 */
class PompeAChaleurTest {

    private static final double DELTA = 1e-9;
    private static final double P_MAX = 10;
    private static final double COP_REF = 3;
    private static final double A = 0.1;
    private static final double T_CONSIGNE = 20;
    private static final double T_REF = 7;
    private static final double K_LOGEMENT = 0.15;
    private static final LocalDateTime INSTANT = LocalDateTime.of(2026, 1, 15, 8, 0);

    private ConditionsEnvironnementales conditions;
    private ZoneReseau zone;
    private PompeAChaleur pac;

    @BeforeEach
    void setUp() {
        conditions = new ConditionsEnvironnementales(0, 0, T_REF);
        zone = new ZoneReseau(1000, 0.01, conditions);
        pac = new PompeAChaleur("PAC", zone, P_MAX, COP_REF, A, T_CONSIGNE, T_REF, K_LOGEMENT);
    }

    @Test
    @DisplayName("Arrêtée : consommation et besoin nuls")
    void arreteeNeConsommeRien() {
        conditions.setTemperature(-5);
        assertEquals(0.0, pac.consommerEnergie(INSTANT), DELTA);
        assertEquals(0.0, pac.besoinEnergie(), DELTA);
    }

    @Test
    @DisplayName("Il fait plus chaud dehors que la consigne : consommation nulle")
    void plusChaudQueLaConsigne() {
        conditions.setTemperature(25);
        pac.activer();
        assertEquals(0.0, pac.consommerEnergie(INSTANT), DELTA);
        assertEquals(0.0, pac.besoinEnergie(), DELTA);
    }

    @Test
    @DisplayName("À la température de référence (7 °C) : P_th / COP_ref")
    void aLaTemperatureDeReference() {
        conditions.setTemperature(T_REF);
        pac.activer();
        double attendu = 0.65;
        assertEquals(attendu, pac.consommerEnergie(INSTANT), DELTA);
    }

    @Test
    @DisplayName("Par grand froid (−30 °C) : le COP est ramené à 1")
    void grandFroidCopPlancher() {
        conditions.setTemperature(-30);
        pac.activer();
        double attendu = 7.5;
        assertEquals(attendu, pac.consommerEnergie(INSTANT), DELTA);
    }

    @Test
    @DisplayName("Consommation plafonnée à la puissance maximale, mais pas le besoin")
    void consommationPlafonneeBesoinNon() {
        conditions.setTemperature(-30);
        PompeAChaleur petite = new PompeAChaleur("petite PAC", zone, 1, COP_REF, A,
                T_CONSIGNE, T_REF, K_LOGEMENT);
        petite.activer();
        assertTrue(petite.besoinEnergie() > 1);
        assertEquals(1.0, petite.consommerEnergie(INSTANT), DELTA);
    }

    @Test
    @DisplayName("Le besoin est égal à la consommation quand elle n'est pas plafonnée")
    void besoinEgalConsommation() {
        conditions.setTemperature(0);
        pac.activer();
        assertEquals(pac.besoinEnergie(), pac.consommerEnergie(INSTANT), DELTA);
    }

    @Test
    @DisplayName("Démarrage programmé : démarre à l'instant prévu")
    void demarrageProgramme() {
        conditions.setTemperature(0);
        pac.reprogrammer(INSTANT);
        assertTrue(pac.consommerEnergie(INSTANT) > 0);
        assertTrue(pac.estActif());
    }

    @Test
    @DisplayName("Demander le besoin ne démarre pas une PAC programmée")
    void besoinSansEffetDeBord() {
        conditions.setTemperature(0);
        pac.reprogrammer(INSTANT);
        assertEquals(0.0, pac.besoinEnergie(), DELTA);
        assertFalse(pac.estActif());
    }

    @Test
    @DisplayName("kLogement négatif ou COP de référence inférieur à 1 : refusés")
    void parametresInvalides() {
        assertThrows(IllegalArgumentException.class,
                () -> new PompeAChaleur("PAC", zone, P_MAX, COP_REF, A, T_CONSIGNE, T_REF, -0.1));
        assertThrows(IllegalArgumentException.class,
                () -> new PompeAChaleur("PAC", zone, P_MAX, 0.5, A, T_CONSIGNE, T_REF, K_LOGEMENT));
    }
}
