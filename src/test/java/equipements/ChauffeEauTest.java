package equipements;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.ZoneReseau;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests de {@link ChauffeEau}. Unité de test : 2 kW, ballon de 200 L, consigne
 * de
 * 60 °C, eau froide à 10 °C, pièce à 20 °C ; c = 1,163 Wh/(L·K).
 */
class ChauffeEauTest {

    private static final double DELTA = 1e-9;
    private static final double P = 2;
    private static final double VOLUME = 200;
    private static final double T_CONSIGNE = 60;
    private static final double T_FROIDE = 10;
    private static final double T_AMBIANTE = 20;
    private static final LocalDateTime INSTANT = LocalDateTime.of(2026, 1, 15, 8, 0);

    private static final ZoneReseau ZONE = new ZoneReseau(1000, 0.01, new ConditionsEnvironnementales(0, 0, 5));

    /**
     * Chauffe-eau de test, avec un coefficient de pertes et un soutirage choisis.
     */
    private static ChauffeEau chauffeEau(double k, double volumeUtilise) {
        return new ChauffeEau("Chauffe-eau", ZONE, P, VOLUME, T_CONSIGNE, T_FROIDE,
                volumeUtilise, k, T_AMBIANTE);
    }

    @Test
    @DisplayName("À la création, le ballon est à la consigne : besoin nul")
    void besoinInitialNul() {
        assertEquals(0.0, chauffeEau(0.1, 20).besoinEnergie(), DELTA);
    }

    @Test
    @DisplayName("Sans pertes ni soutirage : rien ne change")
    void sansPertesNiSoutirage() {
        ChauffeEau ce = chauffeEau(0, 0);
        ce.activer();
        assertEquals(0.0, ce.consommerEnergie(INSTANT), DELTA);
        assertEquals(0.0, ce.besoinEnergie(), DELTA);
    }

    @Test
    @DisplayName("Arrêté, pertes seules (k = 0,1) : ne consomme rien, mais le besoin augmente")
    void pertesSeulesArrete() {
        ChauffeEau ce = chauffeEau(0.1, 0);
        assertEquals(0.0, ce.consommerEnergie(INSTANT), DELTA);
        double attendu = 0.9304;
        assertEquals(attendu, ce.besoinEnergie(), DELTA);
    }

    @Test
    @DisplayName("Arrêté, soutirage seul (20 L/h) : ne consomme rien, mais le besoin augmente")
    void soutirageSeulArrete() {
        ChauffeEau ce = chauffeEau(0, 20);
        assertEquals(0.0, ce.consommerEnergie(INSTANT), DELTA);
        double attendu = 1.163;
        assertEquals(attendu, ce.besoinEnergie(), DELTA);
    }

    @Test
    @DisplayName("Actif, pertes seules (k = 0,1) : réchauffe complète, puis besoin nul")
    void rechauffeComplete() {
        ChauffeEau ce = chauffeEau(0.1, 0);
        ce.activer();
        double attendu = 0.9304;
        assertEquals(attendu, ce.consommerEnergie(INSTANT), DELTA);
        assertEquals(0.0, ce.besoinEnergie(), DELTA);
    }

    @Test
    @DisplayName("Actif, gros soutirage (100 L/h) : réchauffe plafonnée, il reste un besoin")
    void rechauffePlafonnee() {
        ChauffeEau ce = chauffeEau(0, 100);
        ce.activer();
        assertEquals(P, ce.consommerEnergie(INSTANT), DELTA);
        double attendu = 3.815;
        assertEquals(attendu, ce.besoinEnergie(), DELTA);
    }

    @Test
    @DisplayName("Paramètres hors bornes : refusés")
    void parametresInvalides() {
        assertThrows(IllegalArgumentException.class,
                () -> new ChauffeEau("CE", ZONE, P, 0, T_CONSIGNE, T_FROIDE, 0, 0.1, T_AMBIANTE));
        assertThrows(IllegalArgumentException.class, () -> chauffeEau(-0.1, 20));
        assertThrows(IllegalArgumentException.class, () -> chauffeEau(1.1, 20));
        assertThrows(IllegalArgumentException.class, () -> chauffeEau(0.1, -1));
        assertThrows(IllegalArgumentException.class, () -> chauffeEau(0.1, VOLUME + 1));
    }
}
