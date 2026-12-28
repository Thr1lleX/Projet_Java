package marche;

import commun.JeuDeTest;
import exceptions.OffreInvalideException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static commun.JeuDeTest.DELTA;
import static commun.JeuDeTest.MIDI;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests des trois règles de prix, appelées directement, sans passer par le marché.
 * Seule l'enchère utilise la demande servie ; les deux autres reçoivent {@code null}.
 */
class StrategiesTarificationTest {

    private static Offre vente(double quantite, double prix) throws OffreInvalideException {
        return new Offre(JeuDeTest.membre(100), TypeOffre.VENTE, quantite, prix);
    }

    private static Offre achat(double quantite, double prix) throws OffreInvalideException {
        return new Offre(JeuDeTest.membre(100), TypeOffre.ACHAT, quantite, prix);
    }

    // --- Prix fixe ---

    @Test
    @DisplayName("Prix fixe : le même prix, quels que soient le carnet et l'heure")
    void prixFixe() throws OffreInvalideException {
        StrategieTarification strategie = new PrixFixeCommunautaire(0.15);
        assertEquals(0.15, strategie.calculerPrix(List.of(), List.of(), null, MIDI), DELTA);
        assertEquals(0.15, strategie.calculerPrix(List.of(vente(1, 0.10)), List.of(achat(50, 0.30)),
                null, LocalDateTime.of(2026, 6, 15, 19, 0)), DELTA);
    }

    @Test
    @DisplayName("Prix fixe ou prix de base négatif refusé, prix nul accepté")
    void prixNegatifsRefuses() {
        assertThrows(IllegalArgumentException.class, () -> new PrixFixeCommunautaire(-0.01));
        assertEquals(0.0, new PrixFixeCommunautaire(0).calculerPrix(List.of(), List.of(), null, MIDI), DELTA);
        assertThrows(IllegalArgumentException.class, () -> new TarificationDynamique(-0.01));
    }

    // --- Enchère ---

    @Test
    @DisplayName("Enchère : chaque acheteur paie sa propre limite")
    void enchere() throws OffreInvalideException {
        Offre a = achat(1, 0.22);
        Offre b = achat(1, 0.18);
        StrategieTarification strategie = new EnchereMeilleurPrix();
        assertEquals(0.22, strategie.calculerPrix(List.of(), List.of(a, b), a, MIDI), DELTA);
        assertEquals(0.18, strategie.calculerPrix(List.of(), List.of(a, b), b, MIDI), DELTA);
    }

    // --- Tarification dynamique : base 0,20 €/kWh ---

    /** Prix dynamique pour 10 kWh offerts, une demande et une heure données. */
    private static double prixDynamique(double demande, int heure, int minute) throws OffreInvalideException {
        return new TarificationDynamique(0.20).calculerPrix(List.of(vente(10, 0.10)),
                List.of(achat(demande, 0.30)), null, LocalDateTime.of(2026, 6, 15, heure, minute));
    }

    @Test
    @DisplayName("Dynamique : -20 % la nuit, +30 % en pointe, bornes horaires comprises")
    void dynamiqueSelonHeure() throws OffreInvalideException {
        assertEquals(0.16, prixDynamique(10, 0, 0), DELTA);
        assertEquals(0.16, prixDynamique(10, 5, 59), DELTA);
        assertEquals(0.20, prixDynamique(10, 6, 0), DELTA);
        assertEquals(0.20, prixDynamique(10, 17, 59), DELTA);
        assertEquals(0.26, prixDynamique(10, 18, 0), DELTA);
        assertEquals(0.26, prixDynamique(10, 20, 59), DELTA);
        assertEquals(0.20, prixDynamique(10, 21, 0), DELTA);
    }

    @Test
    @DisplayName("Dynamique : le prix suit le rapport demande / offre, borné entre 0,5 et 2, et se combine à l'heure")
    void dynamiqueSelonEquilibre() throws OffreInvalideException {
        assertEquals(0.30, prixDynamique(15, 12, 0), DELTA);  // rapport 1,5
        assertEquals(0.16, prixDynamique(8, 12, 0), DELTA);   // rapport 0,8
        assertEquals(0.40, prixDynamique(100, 12, 0), DELTA); // rapport 10, ramené à 2
        assertEquals(0.10, prixDynamique(1, 12, 0), DELTA);   // rapport 0,1, ramené à 0,5
        assertEquals(0.39, prixDynamique(15, 19, 0), DELTA);  // 0,20 × 1,3 × 1,5
    }

    @Test
    @DisplayName("Dynamique : l'équilibre porte sur le total du carnet")
    void dynamiqueSommeDuCarnet() throws OffreInvalideException {
        List<Offre> offres = List.of(vente(6, 0.10), vente(4, 0.12));
        List<Offre> demandes = List.of(achat(5, 0.30), achat(10, 0.25));
        assertEquals(0.30, new TarificationDynamique(0.20).calculerPrix(offres, demandes, null, MIDI), DELTA);
    }

    @Test
    @DisplayName("Dynamique : sans aucune offre, facteur maximal au lieu d'une division par zéro")
    void dynamiqueSansOffre() throws OffreInvalideException {
        assertEquals(0.40, new TarificationDynamique(0.20)
                .calculerPrix(List.of(), List.of(achat(1, 0.30)), null, MIDI), DELTA);
    }
}
