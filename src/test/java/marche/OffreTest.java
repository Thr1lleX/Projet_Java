package marche;

import commun.JeuDeTest;
import exceptions.OffreInvalideException;
import membres.MembreCommunaute;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static commun.JeuDeTest.DELTA;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests de {@link Offre} : validité à la création et consommation progressive de la quantité. */
class OffreTest {

    private MembreCommunaute membre;
    private Offre offre;

    @BeforeEach
    void setUp() throws OffreInvalideException {
        membre = JeuDeTest.membre(100);
        offre = new Offre(membre, TypeOffre.VENTE, 10, 0.12);
    }

    @Test
    @DisplayName("À la création : attributs conservés, offre non épuisée")
    void etatInitial() {
        assertSame(membre, offre.getMembreEmetteur());
        assertEquals(TypeOffre.VENTE, offre.getType());
        assertEquals(10.0, offre.getQuantite(), DELTA);
        assertEquals(0.12, offre.getPrixLimite(), DELTA);
        assertFalse(offre.estEpuisee());
    }

    @Test
    @DisplayName("Émetteur ou type absent, quantité nulle ou négative, prix négatif : refusés")
    void constructeurRefuseParametresInvalides() {
        assertThrows(OffreInvalideException.class, () -> new Offre(null, TypeOffre.VENTE, 1, 0.1));
        assertThrows(OffreInvalideException.class, () -> new Offre(membre, null, 1, 0.1));
        assertThrows(OffreInvalideException.class, () -> new Offre(membre, TypeOffre.VENTE, 0, 0.1));
        assertThrows(OffreInvalideException.class, () -> new Offre(membre, TypeOffre.VENTE, -1, 0.1));
        assertThrows(OffreInvalideException.class, () -> new Offre(membre, TypeOffre.VENTE, 1, -0.1));
        // Un prix nul est permis : énergie donnée.
        assertDoesNotThrow(() -> new Offre(membre, TypeOffre.VENTE, 1, 0));
    }

    @Test
    @DisplayName("La quantité diminue à chaque échange, jusqu'à épuisement")
    void reductionJusquAEpuisement() throws OffreInvalideException {
        offre.reduireQuantite(4);
        assertEquals(6.0, offre.getQuantite(), DELTA);
        assertFalse(offre.estEpuisee());
        offre.reduireQuantite(6);
        assertEquals(0.0, offre.getQuantite(), DELTA);
        assertTrue(offre.estEpuisee());
    }

    @Test
    @DisplayName("Réduction nulle, négative ou trop grande : refusée, quantité inchangée")
    void reductionInvalide() {
        assertThrows(OffreInvalideException.class, () -> offre.reduireQuantite(0));
        assertThrows(OffreInvalideException.class, () -> offre.reduireQuantite(-1));
        assertThrows(OffreInvalideException.class, () -> offre.reduireQuantite(10.01));
        assertEquals(10.0, offre.getQuantite(), DELTA);
    }
}
