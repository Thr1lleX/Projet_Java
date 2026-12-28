package equipements;

import org.junit.jupiter.api.BeforeEach;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.ZoneReseau;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests du modèle en 4 plages de {@link Eolienne}.
 * Éolienne de test : 100 kW, ventMin = 3 m/s, ventNominal = 12 m/s, ventMax =
 * 25 m/s.
 */
class EolienneTest {

    private static final double DELTA = 1e-9;
    private static final LocalDateTime INSTANT = LocalDateTime.of(2026, 6, 21, 12, 0);
    private static final double PN = 100;

    private ConditionsEnvironnementales conditions;
    private ZoneReseau zone;
    private Eolienne eolienne;

    @BeforeEach
    void setUp() {
        conditions = new ConditionsEnvironnementales(0, 0, 15);
        zone = new ZoneReseau(1000, 0.01, conditions);
        eolienne = new Eolienne("Éolienne", zone, PN, 3, 12, 25);
    }

    private double productionPourVent(double vitesse) {
        conditions.setVitesseVent(vitesse);
        return eolienne.produireEnergie(INSTANT);
    }

    @Test
    @DisplayName("Vent inférieur à ventMin : production nulle")
    void ventSousMin() {
        assertEquals(0.0, productionPourVent(2), DELTA);
    }

    @Test
    @DisplayName("Vent égal à ventMin : production nulle (début de la montée, sans saut)")
    void ventEgalMin() {
        assertEquals(0.0, productionPourVent(3), DELTA);
    }

    @Test
    @DisplayName("Vent au milieu de la montée : production selon la formule cubique")
    void ventMiMontee() {
        double attendu = 12.5;
        assertEquals(attendu, productionPourVent(7.5), DELTA);
    }

    @Test
    @DisplayName("Vent égal à ventNominal : puissance nominale")
    void ventEgalNominal() {
        assertEquals(PN, productionPourVent(12), DELTA);
    }

    @Test
    @DisplayName("Vent entre ventNominal et ventMax : puissance nominale")
    void ventPlateau() {
        assertEquals(PN, productionPourVent(20), DELTA);
    }

    @Test
    @DisplayName("Vent égal à ventMax : arrêt de sécurité")
    void ventEgalMax() {
        assertEquals(0.0, productionPourVent(25), DELTA);
    }

    @Test
    @DisplayName("Vent supérieur à ventMax : arrêt de sécurité")
    void ventAuDessusMax() {
        assertEquals(0.0, productionPourVent(30), DELTA);
    }

    @Test
    @DisplayName("Le constructeur impose 0 <= ventMin < ventNominal < ventMax")
    void constructeurRefuseVitessesIncoherentes() {
        assertThrows(IllegalArgumentException.class, () -> new Eolienne("E", zone, PN, -1, 12, 25));
        assertThrows(IllegalArgumentException.class, () -> new Eolienne("E", zone, PN, 12, 12, 25));
        assertThrows(IllegalArgumentException.class, () -> new Eolienne("E", zone, PN, 3, 25, 25));
        assertThrows(IllegalArgumentException.class, () -> new Eolienne("E", zone, PN, 3, 30, 25));
    }
}
