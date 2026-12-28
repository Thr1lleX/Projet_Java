package marche;

import commun.JeuDeTest;
import exceptions.EnergieException;
import exceptions.OffreInvalideException;
import membres.MembreCommunaute;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.ZoneReseau;

import java.util.List;

import static commun.JeuDeTest.DELTA;
import static commun.JeuDeTest.MIDI;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de {@link MarcheEnergie} : carnet d'ordres, appariement et règlement.
 * Sauf mention contraire : prix fixe de 0,15 €/kWh, zone sans pertes de 100 kWh.
 */
class MarcheEnergieTest {

    private MarcheEnergie marche;
    private ZoneReseau zone;

    @BeforeEach
    void setUp() {
        marche = new MarcheEnergie(new PrixFixeCommunautaire(0.15));
        zone = JeuDeTest.zone(100);
    }

    /** Dépose une offre de vente et la renvoie. */
    private Offre vendre(MembreCommunaute membre, double quantite, double prixMin) throws EnergieException {
        Offre offre = new Offre(membre, TypeOffre.VENTE, quantite, prixMin);
        marche.soumettreOffre(offre, MIDI);
        return offre;
    }

    /** Dépose une demande d'achat et la renvoie. */
    private Offre acheter(MembreCommunaute membre, double quantite, double prixMax) throws EnergieException {
        Offre offre = new Offre(membre, TypeOffre.ACHAT, quantite, prixMax);
        marche.soumettreOffre(offre, MIDI);
        return offre;
    }

    // --- Stratégie ---

    @Test
    @DisplayName("La stratégie est obligatoire et remplaçable en cours de route")
    void changementDeStrategie() throws EnergieException {
        StrategieTarification nouvelle = new PrixFixeCommunautaire(0.18);
        marche.changerStrategie(nouvelle);
        assertSame(nouvelle, marche.getStrategie());
        assertThrows(IllegalArgumentException.class, () -> marche.changerStrategie(null));
        assertThrows(IllegalArgumentException.class, () -> new MarcheEnergie(null));

        vendre(JeuDeTest.membre(100), 1, 0.10);
        acheter(JeuDeTest.membre(100), 1, 0.20);
        assertEquals(0.18, marche.matcher(zone, MIDI).get(0).getPrix(), DELTA);
    }

    // --- Carnet d'ordres ---

    @Test
    @DisplayName("Une offre absente ou épuisée est refusée")
    void soumissionInvalide() throws EnergieException {
        Offre epuisee = new Offre(JeuDeTest.membre(100), TypeOffre.VENTE, 3, 0.12);
        epuisee.reduireQuantite(3);
        assertThrows(OffreInvalideException.class, () -> marche.soumettreOffre(null, MIDI));
        assertThrows(OffreInvalideException.class, () -> marche.soumettreOffre(epuisee, MIDI));
        assertTrue(marche.getOffresVente().isEmpty());
    }

    @Test
    @DisplayName("Une même offre n'entre qu'une fois dans le carnet")
    void doubleDepotRefuse() throws EnergieException {
        Offre vente = vendre(JeuDeTest.membre(100), 3, 0.12);
        assertThrows(OffreInvalideException.class, () -> marche.soumettreOffre(vente, MIDI));
        assertEquals(List.of(vente), marche.getOffresVente());
    }

    @Test
    @DisplayName("Retirer une offre indique si elle était dans le carnet")
    void retrait() throws EnergieException {
        Offre vente = vendre(JeuDeTest.membre(100), 3, 0.12);
        Offre achat = acheter(JeuDeTest.membre(100), 5, 0.18);
        assertTrue(marche.retirerOffre(vente));
        assertTrue(marche.retirerOffre(achat));
        assertFalse(marche.retirerOffre(vente));
        assertTrue(marche.getOffresVente().isEmpty());
        assertTrue(marche.getDemandesAchat().isEmpty());
    }

    @Test
    @DisplayName("Les listes renvoyées ne sont pas modifiables de l'extérieur")
    void listesProtegees() {
        assertThrows(UnsupportedOperationException.class, () -> marche.getOffresVente().add(null));
        assertThrows(UnsupportedOperationException.class, () -> marche.getDemandesAchat().add(null));
        assertThrows(UnsupportedOperationException.class, () -> marche.getTransactions().add(null));
    }

    // --- Appariement ---

    @Test
    @DisplayName("Exécution partielle : on échange la plus petite quantité, le reste attend")
    void executionPartielle() throws EnergieException {
        MembreCommunaute vendeur = JeuDeTest.membre(100);
        MembreCommunaute acheteur = JeuDeTest.membre(100);
        vendre(vendeur, 3, 0.12);
        Offre achat = acheter(acheteur, 5, 0.18);

        List<Transaction> cycle = marche.matcher(zone, MIDI);

        assertEquals(1, cycle.size());
        Transaction t = cycle.get(0);
        assertEquals(StatutTransaction.EXECUTEE, t.getStatut());
        assertEquals(MIDI, t.getHorodatage());
        assertSame(vendeur, t.getVendeur());
        assertSame(acheteur, t.getAcheteur());
        assertEquals(3.0, t.getQuantite(), DELTA);
        assertEquals(0.15, t.getPrix(), DELTA);
        // 3 kWh × 0,15 €/kWh = 0,45 €
        assertEquals(100.45, vendeur.getSolde(), DELTA);
        assertEquals(99.55, acheteur.getSolde(), DELTA);
        // La vente est épuisée ; il manque encore 2 kWh à l'acheteur.
        assertTrue(marche.getOffresVente().isEmpty());
        assertEquals(List.of(achat), marche.getDemandesAchat());
        assertEquals(2.0, achat.getQuantite(), DELTA);
    }

    @Test
    @DisplayName("Un acheteur se sert chez plusieurs vendeurs, du moins cher au plus cher")
    void vendeursLesMoinsChersDAbord() throws EnergieException {
        MembreCommunaute cher = JeuDeTest.membre(100);
        MembreCommunaute bonMarche = JeuDeTest.membre(100);
        Offre venteChere = vendre(cher, 4, 0.14);
        vendre(bonMarche, 4, 0.10);
        acheter(JeuDeTest.membre(100), 6, 0.20);

        List<Transaction> cycle = marche.matcher(zone, MIDI);

        assertEquals(2, cycle.size());
        assertSame(bonMarche, cycle.get(0).getVendeur());
        assertEquals(4.0, cycle.get(0).getQuantite(), DELTA);
        assertSame(cher, cycle.get(1).getVendeur());
        assertEquals(2.0, cycle.get(1).getQuantite(), DELTA);
        assertEquals(2.0, venteChere.getQuantite(), DELTA);
        assertTrue(marche.getDemandesAchat().isEmpty());
    }

    @Test
    @DisplayName("Quand l'énergie manque, l'acheteur le plus offrant est servi en premier")
    void acheteursLesPlusOffrantsDAbord() throws EnergieException {
        MembreCommunaute modeste = JeuDeTest.membre(100);
        MembreCommunaute genereux = JeuDeTest.membre(100);
        acheter(modeste, 4, 0.16);
        acheter(genereux, 4, 0.20);
        vendre(JeuDeTest.membre(100), 5, 0.10);

        List<Transaction> cycle = marche.matcher(zone, MIDI);

        assertEquals(2, cycle.size());
        assertSame(genereux, cycle.get(0).getAcheteur());
        assertEquals(4.0, cycle.get(0).getQuantite(), DELTA);
        assertSame(modeste, cycle.get(1).getAcheteur());
        assertEquals(1.0, cycle.get(1).getQuantite(), DELTA);
    }

    @Test
    @DisplayName("Vendeur trop cher pour l'acheteur : aucune transaction, le carnet est conservé")
    void limitesIncompatibles() throws EnergieException {
        vendre(JeuDeTest.membre(100), 3, 0.20);
        acheter(JeuDeTest.membre(100), 3, 0.10);
        assertTrue(marche.matcher(zone, MIDI).isEmpty());
        assertEquals(1, marche.getOffresVente().size());
        assertEquals(1, marche.getDemandesAchat().size());
    }

    @Test
    @DisplayName("Limites égales au prix du marché : l'échange a lieu")
    void limitesEgalesAuPrix() throws EnergieException {
        vendre(JeuDeTest.membre(100), 3, 0.15);
        acheter(JeuDeTest.membre(100), 3, 0.15);
        assertEquals(1, marche.matcher(zone, MIDI).size());
    }

    @Test
    @DisplayName("Prix du marché sous la limite du vendeur, ou au-dessus de celle de l'acheteur : pas d'échange")
    void prixHorsLimites() throws EnergieException {
        vendre(JeuDeTest.membre(100), 3, 0.10);
        acheter(JeuDeTest.membre(100), 3, 0.20);
        marche.changerStrategie(new PrixFixeCommunautaire(0.05));
        assertTrue(marche.matcher(zone, MIDI).isEmpty());
        marche.changerStrategie(new PrixFixeCommunautaire(0.25));
        assertTrue(marche.matcher(zone, MIDI).isEmpty());
    }

    @Test
    @DisplayName("Un membre n'achète jamais sa propre énergie")
    void pasDEchangeAvecSoiMeme() throws EnergieException {
        MembreCommunaute membre = JeuDeTest.membre(100);
        vendre(membre, 3, 0.10);
        acheter(membre, 3, 0.20);
        assertTrue(marche.matcher(zone, MIDI).isEmpty());
    }

    // --- Refus ---

    @Test
    @DisplayName("Acheteur sans fonds : ANNULEE, soldes et offres inchangés")
    void annulationSoldeInsuffisant() throws EnergieException {
        // 10 kWh × 0,15 € = 1,50 € : le solde passerait à -50,50 €, sous le seuil de -50 €.
        MembreCommunaute vendeur = JeuDeTest.membre(100);
        MembreCommunaute acheteur = JeuDeTest.membre(-49);
        Offre vente = vendre(vendeur, 10, 0.10);
        Offre achat = acheter(acheteur, 10, 0.20);

        List<Transaction> cycle = marche.matcher(zone, MIDI);

        assertEquals(1, cycle.size());
        assertEquals(StatutTransaction.ANNULEE, cycle.get(0).getStatut());
        assertEquals(100.0, vendeur.getSolde(), DELTA);
        assertEquals(-49.0, acheteur.getSolde(), DELTA);
        assertEquals(10.0, vente.getQuantite(), DELTA);
        assertEquals(10.0, achat.getQuantite(), DELTA);
    }

    // --- Historique ---

    @Test
    @DisplayName("L'historique garde toutes les transactions, y compris celles qui ont échoué")
    void historiqueComplet() throws EnergieException {
        vendre(JeuDeTest.membre(100), 3, 0.10);
        acheter(JeuDeTest.membre(100), 3, 0.20);
        List<Transaction> premier = marche.matcher(zone, MIDI);

        vendre(JeuDeTest.membre(100), 10, 0.10);
        acheter(JeuDeTest.membre(-49), 10, 0.20);
        List<Transaction> second = marche.matcher(zone, MIDI.plusHours(1));

        assertEquals(List.of(premier.get(0), second.get(0)), marche.getTransactions());
        assertEquals(StatutTransaction.EXECUTEE, marche.getTransactions().get(0).getStatut());
        assertEquals(StatutTransaction.ANNULEE, marche.getTransactions().get(1).getStatut());
    }

    // --- Avec les autres stratégies ---

    @Test
    @DisplayName("Tarification dynamique : le prix reflète l'équilibre du carnet")
    void dynamiqueDansLeMarche() throws EnergieException {
        marche.changerStrategie(new TarificationDynamique(0.10));
        vendre(JeuDeTest.membre(100), 10, 0.10);
        acheter(JeuDeTest.membre(100), 15, 0.20);
        // Rapport demande / offre = 1,5 à midi : 0,10 × 1,5 = 0,15 €/kWh.
        List<Transaction> cycle = marche.matcher(zone, MIDI);
        assertEquals(1, cycle.size());
        assertEquals(0.15, cycle.get(0).getPrix(), DELTA);
    }
}
