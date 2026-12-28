
package marche;

import commun.JeuDeTest;
import contrats.ContratFixe;
import exceptions.EnergieException;
import exceptions.OffreInvalideException;
import membres.MembreCommunaute;
import membres.ProsommateurResidentiel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.Position;
import reseau.ZoneReseau;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static commun.JeuDeTest.DELTA;
import static commun.JeuDeTest.MIDI;
import static org.junit.jupiter.api.Assertions.*;

class MarcheEnergieTest {

    private MarcheEnergie marche;
    private ZoneReseau zone;

    private static final LocalDateTime INSTANT =
            LocalDateTime.of(2026, 6, 15, 12, 0);

    @BeforeEach
    void setUp() {
        marche = new MarcheEnergie(new PrixFixeCommunautaire(0.15));
        zone = JeuDeTest.zone(100);
    }

    private MembreCommunaute membre(double solde) {
        return new ProsommateurResidentiel(
                new Position(0, 0),
                new ContratFixe(
                        LocalDate.of(2026, 1, 1),
                        LocalDate.of(2026, 12, 31),
                        0.30),
                solde,
                1);
    }

    private ZoneReseau zone(double capacite) {
        return new ZoneReseau(
                capacite, 0,
                new ConditionsEnvironnementales(0, 0, 20));
    }

    private Offre vendre(MembreCommunaute membre,
                         double quantite,
                         double prixMin) throws EnergieException {
        Offre offre = new Offre(membre, TypeOffre.VENTE, quantite, prixMin);
        marche.soumettreOffre(offre, MIDI);
        return offre;
    }

    private Offre acheter(MembreCommunaute membre,
                          double quantite,
                          double prixMax) throws EnergieException {
        Offre offre = new Offre(membre, TypeOffre.ACHAT, quantite, prixMax);
        marche.soumettreOffre(offre, MIDI);
        return offre;
    }

    private Offre offre(MembreCommunaute membre,
                        TypeOffre type,
                        double quantite,
                        double prix)
            throws OffreInvalideException {
        return new Offre(membre, type, quantite, prix);
    }

    // --- Stratégie ---

    @Test
    @DisplayName("La stratégie est obligatoire et remplaçable")
    void changementDeStrategie() throws EnergieException {
        StrategieTarification nouvelle = new PrixFixeCommunautaire(0.18);

        marche.changerStrategie(nouvelle);

        assertSame(nouvelle, marche.getStrategie());
        assertThrows(IllegalArgumentException.class,
                () -> marche.changerStrategie(null));
        assertThrows(IllegalArgumentException.class,
                () -> new MarcheEnergie(null));

        vendre(JeuDeTest.membre(100), 1, 0.10);
        acheter(JeuDeTest.membre(100), 1, 0.20);

        assertEquals(0.18, marche.matcher(zone, MIDI).get(0).getPrix(), DELTA);
    }

    @Test
    void calculeLePrixAvecChacuneDesStrategies() throws Exception {
        MembreCommunaute vendeur = membre(0);
        MembreCommunaute acheteur = membre(10);

        Offre vente = offre(vendeur, TypeOffre.VENTE, 2, 0.10);
        Offre achat = offre(acheteur, TypeOffre.ACHAT, 2, 0.30);

        List<Offre> ventes = List.of(vente);
        List<Offre> achats = List.of(achat);

        assertEquals(0.25,
                new PrixFixeCommunautaire(0.25)
                        .calculerPrix(ventes, achats, INSTANT), DELTA);

        assertEquals(0.30,
                new EnchereMeilleurPrix()
                        .calculerPrix(ventes, achats, INSTANT), DELTA);

        assertEquals(0.20,
                new TarificationDynamique(0.20)
                        .calculerPrix(ventes, achats, INSTANT), DELTA);
    }

    // --- Carnet d'ordres ---

    @Test
    void soumetLesOffresDansLeCarnetCorrespondant() throws Exception {
        Offre vente = offre(membre(0), TypeOffre.VENTE, 4, 0.10);
        Offre achat = offre(membre(10), TypeOffre.ACHAT, 3, 0.30);

        marche.soumettreOffre(vente);
        marche.soumettreOffre(achat);

        assertEquals(List.of(vente), marche.getOffresVente());
        assertEquals(List.of(achat), marche.getDemandesAchat());

        assertThrows(UnsupportedOperationException.class,
                () -> marche.getOffresVente().clear());
    }

    @Test
    @DisplayName("Une offre absente ou épuisée est refusée")
    void soumissionInvalide() throws EnergieException {
        Offre epuisee = new Offre(
                JeuDeTest.membre(100), TypeOffre.VENTE, 3, 0.12);

        epuisee.reduireQuantite(3);

        assertThrows(OffreInvalideException.class,
                () -> marche.soumettreOffre(null, MIDI));

        assertThrows(OffreInvalideException.class,
                () -> marche.soumettreOffre(epuisee, MIDI));

        assertTrue(marche.getOffresVente().isEmpty());
    }

    @Test
    void doubleDepotRefuse() throws EnergieException {
        Offre vente = vendre(JeuDeTest.membre(100), 3, 0.12);

        assertThrows(OffreInvalideException.class,
                () -> marche.soumettreOffre(vente, MIDI));

        assertEquals(List.of(vente), marche.getOffresVente());
    }

    @Test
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
    void listesProtegees() {
        assertThrows(UnsupportedOperationException.class,
                () -> marche.getOffresVente().add(null));

        assertThrows(UnsupportedOperationException.class,
                () -> marche.getDemandesAchat().add(null));

        assertThrows(UnsupportedOperationException.class,
                () -> marche.getTransactions().add(null));
    }

    // --- Appariement ---

    @Test
    void apparieUneOffreIntegralementEtRegleLesMembres() throws Exception {
        MarcheEnergie m = new MarcheEnergie(
                new PrixFixeCommunautaire(0.20));

        MembreCommunaute vendeur = membre(5);
        MembreCommunaute acheteur = membre(10);

        m.soumettreOffre(offre(vendeur, TypeOffre.VENTE, 2, 0.10));
        m.soumettreOffre(offre(acheteur, TypeOffre.ACHAT, 2, 0.30));

        List<Transaction> cycle = m.matcher(zone(10), INSTANT);

        assertEquals(1, cycle.size());

        Transaction transaction = cycle.get(0);

        assertAll(
                () -> assertEquals(StatutTransaction.EXECUTEE,
                        transaction.getStatut()),
                () -> assertEquals(INSTANT, transaction.getHorodatage()),
                () -> assertEquals(2, transaction.getQuantite(), DELTA),
                () -> assertEquals(0.20, transaction.getPrix(), DELTA),
                () -> assertEquals(0.40, transaction.getMontant(), DELTA),
                () -> assertEquals(5.40, vendeur.getSolde(), DELTA),
                () -> assertEquals(9.60, acheteur.getSolde(), DELTA),
                () -> assertTrue(m.getOffresVente().isEmpty()),
                () -> assertTrue(m.getDemandesAchat().isEmpty()),
                () -> assertEquals(cycle, m.getTransactions())
        );
    }

    @Test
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

        assertEquals(100.45, vendeur.getSolde(), DELTA);
        assertEquals(99.55, acheteur.getSolde(), DELTA);

        assertTrue(marche.getOffresVente().isEmpty());
        assertEquals(List.of(achat), marche.getDemandesAchat());
        assertEquals(2.0, achat.getQuantite(), DELTA);
    }

    @Test
    void appariePartiellementEtConserveLesQuantitesRestantes()
            throws Exception {
        MarcheEnergie m = new MarcheEnergie(
                new PrixFixeCommunautaire(0.20));

        MembreCommunaute vendeur = membre(0);
        MembreCommunaute acheteur = membre(10);

        Offre vente = offre(vendeur, TypeOffre.VENTE, 5, 0.10);
        Offre achat = offre(acheteur, TypeOffre.ACHAT, 2, 0.30);

        m.soumettreOffre(vente);
        m.soumettreOffre(achat);

        List<Transaction> cycle = m.matcher(zone(10), INSTANT);

        assertEquals(1, cycle.size());
        assertEquals(2, cycle.get(0).getQuantite(), DELTA);
        assertEquals(3, vente.getQuantite(), DELTA);

        assertTrue(m.getDemandesAchat().isEmpty());
        assertEquals(0.40, vendeur.getSolde(), DELTA);
        assertEquals(9.60, acheteur.getSolde(), DELTA);
    }

    @Test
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
    void limitesIncompatibles() throws EnergieException {
        vendre(JeuDeTest.membre(100), 3, 0.20);
        acheter(JeuDeTest.membre(100), 3, 0.10);

        assertTrue(marche.matcher(zone, MIDI).isEmpty());
        assertEquals(1, marche.getOffresVente().size());
        assertEquals(1, marche.getDemandesAchat().size());
    }

    @Test
    void limitesEgalesAuPrix() throws EnergieException {
        vendre(JeuDeTest.membre(100), 3, 0.15);
        acheter(JeuDeTest.membre(100), 3, 0.15);

        assertEquals(1, marche.matcher(zone, MIDI).size());
    }

    @Test
    void prixHorsLimites() throws EnergieException {
        vendre(JeuDeTest.membre(100), 3, 0.10);
        acheter(JeuDeTest.membre(100), 3, 0.20);

        marche.changerStrategie(new PrixFixeCommunautaire(0.05));
        assertTrue(marche.matcher(zone, MIDI).isEmpty());

        marche.changerStrategie(new PrixFixeCommunautaire(0.25));
        assertTrue(marche.matcher(zone, MIDI).isEmpty());
    }

    @Test
    void pasDEchangeAvecSoiMeme() throws EnergieException {
        MembreCommunaute membre = JeuDeTest.membre(100);

        vendre(membre, 3, 0.10);
        acheter(membre, 3, 0.20);

        assertTrue(marche.matcher(zone, MIDI).isEmpty());
    }

    @Test
    void neMatcheNiPrixIncompatiblesNiOffresDuMemeMembre()
            throws Exception {
        MarcheEnergie m = new MarcheEnergie(
                new PrixFixeCommunautaire(0.20));

        MembreCommunaute membre = membre(10);
        MembreCommunaute autre = membre(10);

        Offre ventePrixEleve = offre(membre, TypeOffre.VENTE, 1, 0.25);
        Offre achatPrixBas = offre(autre, TypeOffre.ACHAT, 1, 0.15);

        m.soumettreOffre(ventePrixEleve);
        m.soumettreOffre(achatPrixBas);

        assertTrue(m.matcher(zone(10), INSTANT).isEmpty());

        MarcheEnergie memeMembre = new MarcheEnergie(
                new PrixFixeCommunautaire(0.20));

        Offre vente = offre(membre, TypeOffre.VENTE, 1, 0.10);
        Offre achat = offre(membre, TypeOffre.ACHAT, 1, 0.30);

        memeMembre.soumettreOffre(vente);
        memeMembre.soumettreOffre(achat);

        assertTrue(memeMembre.matcher(zone(10), INSTANT).isEmpty());
        assertEquals(1, vente.getQuantite(), DELTA);
        assertEquals(1, achat.getQuantite(), DELTA);
    }

    // --- Refus et capacité réseau ---

    @Test
    void marqueLeDepassementReseauSansDebiterNiCrediter()
            throws Exception {
        MarcheEnergie m = new MarcheEnergie(
                new PrixFixeCommunautaire(0.20));

        MembreCommunaute vendeur = membre(5);
        MembreCommunaute acheteur = membre(10);

        Offre vente = offre(vendeur, TypeOffre.VENTE, 2, 0.10);
        Offre achat = offre(acheteur, TypeOffre.ACHAT, 2, 0.30);

        m.soumettreOffre(vente);
        m.soumettreOffre(achat);

        List<Transaction> cycle = m.matcher(zone(1), INSTANT);

        assertEquals(1, cycle.size());
        assertEquals(StatutTransaction.REJETEE_RESEAU,
                cycle.get(0).getStatut());

        assertEquals(5, vendeur.getSolde(), DELTA);
        assertEquals(10, acheteur.getSolde(), DELTA);
        assertEquals(2, vente.getQuantite(), DELTA);
        assertEquals(2, achat.getQuantite(), DELTA);
    }

    @Test
    void annulationSoldeInsuffisant() throws EnergieException {
        MembreCommunaute vendeur = JeuDeTest.membre(100);
        MembreCommunaute acheteur = JeuDeTest.membre(-49);

        Offre vente = vendre(vendeur, 10, 0.10);
        Offre achat = acheter(acheteur, 10, 0.20);

        List<Transaction> cycle = marche.matcher(zone, MIDI);

        assertEquals(1, cycle.size());
        assertEquals(StatutTransaction.ANNULEE,
                cycle.get(0).getStatut());

        assertEquals(100.0, vendeur.getSolde(), DELTA);
        assertEquals(-49.0, acheteur.getSolde(), DELTA);
        assertEquals(10.0, vente.getQuantite(), DELTA);
        assertEquals(10.0, achat.getQuantite(), DELTA);
    }

    @Test
    void historiqueComplet() throws EnergieException {
        vendre(JeuDeTest.membre(100), 3, 0.10);
        acheter(JeuDeTest.membre(100), 3, 0.20);

        List<Transaction> premier = marche.matcher(zone, MIDI);

        vendre(JeuDeTest.membre(100), 10, 0.10);
        acheter(JeuDeTest.membre(-49), 10, 0.20);

        List<Transaction> second =
                marche.matcher(zone, MIDI.plusHours(1));

        assertEquals(
                List.of(premier.get(0), second.get(0)),
                marche.getTransactions());

        assertEquals(StatutTransaction.EXECUTEE,
                marche.getTransactions().get(0).getStatut());

        assertEquals(StatutTransaction.ANNULEE,
                marche.getTransactions().get(1).getStatut());
    }

    // --- Tarification dynamique ---

    @Test
    void dynamiqueDansLeMarche() throws EnergieException {
        marche.changerStrategie(new TarificationDynamique(0.10));

        vendre(JeuDeTest.membre(100), 10, 0.10);
        acheter(JeuDeTest.membre(100), 15, 0.20);

        List<Transaction> cycle = marche.matcher(zone, MIDI);

        assertEquals(1, cycle.size());
        assertEquals(0.15, cycle.get(0).getPrix(), DELTA);
    }
}
