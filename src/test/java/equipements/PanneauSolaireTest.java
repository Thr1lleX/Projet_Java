package equipements;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.ZoneReseau;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests du modèle de production de {@link PanneauSolaire}. */
class PanneauSolaireTest {

    private static final double DELTA = 1e-9;
    private static final LocalDateTime INSTANT = LocalDateTime.of(2026, 6, 21, 12, 0);

    private ConditionsEnvironnementales conditions;
    private ZoneReseau zone;

    @BeforeEach
    void setUp() {
        conditions = new ConditionsEnvironnementales(0, 0, 15);
        zone = new ZoneReseau(1000, 0.01, conditions);
    }

    @Test
    @DisplayName("La nuit (ensoleillement nul), la production est nulle")
    void nuitProductionNulle() {
        PanneauSolaire panneau = new PanneauSolaire("PV", zone, 5, 10, 0.2);
        conditions.setEnsoleillement(0);
        assertEquals(0.0, panneau.produireEnergie(INSTANT), DELTA);
    }

    @Test
    @DisplayName("Ensoleillement moyen : production selon la formule, sans plafonnement")
    void ensoleillementMoyen() {
        PanneauSolaire panneau = new PanneauSolaire("PV", zone, 5, 10, 0.2);
        conditions.setEnsoleillement(500);
        double attendu = 1;
        assertEquals(attendu, panneau.produireEnergie(INSTANT), DELTA);
    }

    @Test
    @DisplayName("Fort ensoleillement : production plafonnée à la puissance nominale")
    void fortEnsoleillementPlafonne() {
        PanneauSolaire panneau = new PanneauSolaire("PV", zone, 5, 40, 0.2);
        conditions.setEnsoleillement(1000);
        double attendu = 5;
        assertEquals(attendu, panneau.produireEnergie(INSTANT), DELTA);
    }

    @Test
    @DisplayName("Le constructeur refuse une surface nulle ou négative")
    void constructeurRefuseSurfaceInvalide() {
        assertThrows(IllegalArgumentException.class, () -> new PanneauSolaire("PV", zone, 5, 0, 0.2));
        assertThrows(IllegalArgumentException.class, () -> new PanneauSolaire("PV", zone, 5, -1, 0.2));
    }

    @Test
    @DisplayName("Le constructeur refuse un rendement hors de ]0 ; 1]")
    void constructeurRefuseRendementInvalide() {
        assertThrows(IllegalArgumentException.class, () -> new PanneauSolaire("PV", zone, 5, 10, 0));
        assertThrows(IllegalArgumentException.class, () -> new PanneauSolaire("PV", zone, 5, 10, 1.5));
    }

    @Test
    @DisplayName("Un rendement de 1 (borne incluse) est accepté")
    void constructeurAccepteRendementUn() {
        assertDoesNotThrow(() -> new PanneauSolaire("PV", zone, 5, 10, 1));
    }
}
