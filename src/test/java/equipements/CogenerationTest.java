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

/** Tests du pilotage de {@link Cogeneration}. Unité de test : 30 kW. */
class CogenerationTest {

    private static final double DELTA = 1e-9;
    private static final double PN = 30;
    private static final LocalDateTime LUNDI_18H = LocalDateTime.of(2026, 3, 9, 18, 0);

    private Cogeneration cogeneration;

    @BeforeEach
    void setUp() {
        ZoneReseau zone = new ZoneReseau(1000, 0.01, new ConditionsEnvironnementales(0, 0, 15));
        cogeneration = new Cogeneration("Cogénération", zone, PN);
    }

    @Test
    @DisplayName("À la création : inactive, sans programmation, production nulle")
    void etatInitial() {
        assertFalse(cogeneration.estActif());
        assertNull(cogeneration.getInstantProgramme());
        assertEquals(0.0, cogeneration.produireEnergie(LUNDI_18H), DELTA);
    }

    @Test
    @DisplayName("Activée : produit sa puissance nominale")
    void activeeProduitPuissanceNominale() {
        cogeneration.activer();
        assertTrue(cogeneration.estActif());
        assertEquals(PN, cogeneration.produireEnergie(LUNDI_18H), DELTA);
    }

    @Test
    @DisplayName("Désactivée après activation : production nulle")
    void desactiveeProduitZero() {
        cogeneration.activer();
        cogeneration.desactiver();
        assertFalse(cogeneration.estActif());
        assertEquals(0.0, cogeneration.produireEnergie(LUNDI_18H), DELTA);
    }

    @Test
    @DisplayName("Avant l'instant programmé : toujours inactive")
    void avantInstantProgramme() {
        cogeneration.reprogrammer(LUNDI_18H);
        assertEquals(0.0, cogeneration.produireEnergie(LUNDI_18H.minusHours(1)), DELTA);
        assertFalse(cogeneration.estActif());
    }

    @Test
    @DisplayName("À l'instant programmé : démarre, et la programmation est consommée")
    void declenchementALInstantProgramme() {
        cogeneration.reprogrammer(LUNDI_18H);
        assertEquals(PN, cogeneration.produireEnergie(LUNDI_18H), DELTA);
        assertTrue(cogeneration.estActif());
        assertNull(cogeneration.getInstantProgramme());
    }

    @Test
    @DisplayName("Désactivée après un démarrage programmé : ne redémarre pas toute seule")
    void desactivationApresDeclenchement() {
        cogeneration.reprogrammer(LUNDI_18H);
        cogeneration.produireEnergie(LUNDI_18H);
        cogeneration.desactiver();
        assertEquals(0.0, cogeneration.produireEnergie(LUNDI_18H.plusHours(5)), DELTA);
    }

    @Test
    @DisplayName("desactiver() n'annule pas une programmation à venir")
    void desactiverConserveLaProgrammation() {
        cogeneration.reprogrammer(LUNDI_18H);
        cogeneration.desactiver();
        assertEquals(LUNDI_18H, cogeneration.getInstantProgramme());
        assertEquals(PN, cogeneration.produireEnergie(LUNDI_18H), DELTA);
    }

    @Test
    @DisplayName("Une nouvelle programmation remplace la précédente")
    void nouvelleProgrammationRemplaceLaPrecedente() {
        cogeneration.reprogrammer(LUNDI_18H);
        cogeneration.reprogrammer(LUNDI_18H.plusDays(1));
        assertEquals(0.0, cogeneration.produireEnergie(LUNDI_18H), DELTA);
        assertEquals(LUNDI_18H.plusDays(1), cogeneration.getInstantProgramme());
    }

    @Test
    @DisplayName("reprogrammer(null) est refusé")
    void reprogrammerNullRefuse() {
        assertThrows(IllegalArgumentException.class, () -> cogeneration.reprogrammer(null));
    }
}
