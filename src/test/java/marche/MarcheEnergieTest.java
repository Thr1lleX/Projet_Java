package marche;

import contrats.ContratFixe;
import exceptions.OffreInvalideException;
import membres.MembreCommunaute;
import membres.ProsommateurResidentiel;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.Position;
import reseau.ZoneReseau;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MarcheEnergieTest {

    private static final LocalDateTime INSTANT = LocalDateTime.of(2026, 6, 15, 12, 0);

    private MembreCommunaute membre(double solde) {
        return new ProsommateurResidentiel(
                new Position(0, 0),
                new ContratFixe(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), 0.30),
                solde,
                1);
    }

    private ZoneReseau zone(double capacite) {
        return new ZoneReseau(capacite, 0,
                new ConditionsEnvironnementales(0, 0, 20));
    }

    private Offre offre(MembreCommunaute membre, TypeOffre type, double quantite, double prix)
            throws OffreInvalideException {
        return new Offre(membre, type, quantite, prix);
    }

    @Test
    void soumetLesOffresDansLeCarnetCorrespondant() throws Exception {
        MarcheEnergie marche = new MarcheEnergie(new PrixFixeCommunautaire(0.20));
        Offre vente = offre(membre(0), TypeOffre.VENTE, 4, 0.10);
        Offre achat = offre(membre(10), TypeOffre.ACHAT, 3, 0.30);

        marche.soumettreOffre(vente);
        marche.soumettreOffre(achat);

        assertEquals(List.of(vente), marche.getOffresVente());
        assertEquals(List.of(achat), marche.getDemandesAchat());
        assertThrows(UnsupportedOperationException.class, () -> marche.getOffresVente().clear());
    }

    @Test
    void apparieUneOffreIntegralementEtRegleLesMembres() throws Exception {
        MarcheEnergie marche = new MarcheEnergie(new PrixFixeCommunautaire(0.20));
        MembreCommunaute vendeur = membre(5);
        MembreCommunaute acheteur = membre(10);
        Offre vente = offre(vendeur, TypeOffre.VENTE, 2, 0.10);
        Offre achat = offre(acheteur, TypeOffre.ACHAT, 2, 0.30);
        marche.soumettreOffre(vente);
        marche.soumettreOffre(achat);

        List<Transaction> cycle = marche.matcher(zone(10), INSTANT);

        assertEquals(1, cycle.size());
        Transaction transaction = cycle.get(0);
        assertAll(
                () -> assertEquals(StatutTransaction.EXECUTEE, transaction.getStatut()),
                () -> assertEquals(INSTANT, transaction.getHorodatage()),
                () -> assertEquals(2, transaction.getQuantite(), 1e-9),
                () -> assertEquals(0.20, transaction.getPrix(), 1e-9),
                () -> assertEquals(0.40, transaction.getMontant(), 1e-9),
                () -> assertEquals(5.40, vendeur.getSolde(), 1e-9),
                () -> assertEquals(9.60, acheteur.getSolde(), 1e-9),
                () -> assertTrue(marche.getOffresVente().isEmpty()),
                () -> assertTrue(marche.getDemandesAchat().isEmpty()),
                () -> assertEquals(cycle, marche.getTransactions()));
    }

    @Test
    void appariePartiellementEtConserveLesQuantitesRestantes() throws Exception {
        MarcheEnergie marche = new MarcheEnergie(new PrixFixeCommunautaire(0.20));
        MembreCommunaute vendeur = membre(0);
        MembreCommunaute acheteur = membre(10);
        Offre vente = offre(vendeur, TypeOffre.VENTE, 5, 0.10);
        Offre achat = offre(acheteur, TypeOffre.ACHAT, 2, 0.30);
        marche.soumettreOffre(vente);
        marche.soumettreOffre(achat);

        List<Transaction> cycle = marche.matcher(zone(10), INSTANT);

        assertEquals(1, cycle.size());
        assertEquals(2, cycle.get(0).getQuantite(), 1e-9);
        assertEquals(3, vente.getQuantite(), 1e-9);
        assertTrue(marche.getDemandesAchat().isEmpty());
        assertEquals(0.40, vendeur.getSolde(), 1e-9);
        assertEquals(9.60, acheteur.getSolde(), 1e-9);
    }

    @Test
    void neMatcheNiPrixIncompatiblesNiOffresDuMemeMembre() throws Exception {
        MarcheEnergie marche = new MarcheEnergie(new PrixFixeCommunautaire(0.20));
        MembreCommunaute membre = membre(10);
        MembreCommunaute autre = membre(10);
        Offre ventePrixEleve = offre(membre, TypeOffre.VENTE, 1, 0.25);
        Offre achatPrixBas = offre(autre, TypeOffre.ACHAT, 1, 0.15);
        marche.soumettreOffre(ventePrixEleve);
        marche.soumettreOffre(achatPrixBas);
        assertTrue(marche.matcher(zone(10), INSTANT).isEmpty());

        MarcheEnergie marcheMemeMembre = new MarcheEnergie(new PrixFixeCommunautaire(0.20));
        Offre vente = offre(membre, TypeOffre.VENTE, 1, 0.10);
        Offre achat = offre(membre, TypeOffre.ACHAT, 1, 0.30);
        marcheMemeMembre.soumettreOffre(vente);
        marcheMemeMembre.soumettreOffre(achat);

        assertTrue(marcheMemeMembre.matcher(zone(10), INSTANT).isEmpty());
        assertEquals(1, vente.getQuantite(), 1e-9);
        assertEquals(1, achat.getQuantite(), 1e-9);
    }

    @Test
    void marqueLeDepassementReseauSansDebiterNiCrediter() throws Exception {
        MarcheEnergie marche = new MarcheEnergie(new PrixFixeCommunautaire(0.20));
        MembreCommunaute vendeur = membre(5);
        MembreCommunaute acheteur = membre(10);
        Offre vente = offre(vendeur, TypeOffre.VENTE, 2, 0.10);
        Offre achat = offre(acheteur, TypeOffre.ACHAT, 2, 0.30);
        marche.soumettreOffre(vente);
        marche.soumettreOffre(achat);

        List<Transaction> cycle = marche.matcher(zone(1), INSTANT);

        assertEquals(1, cycle.size());
        assertEquals(StatutTransaction.REJETEE_RESEAU, cycle.get(0).getStatut());
        assertEquals(5, vendeur.getSolde(), 1e-9);
        assertEquals(10, acheteur.getSolde(), 1e-9);
        assertEquals(2, vente.getQuantite(), 1e-9);
        assertEquals(2, achat.getQuantite(), 1e-9);
    }

    @Test
    void annuleLaTransactionSiLeSoldeAcheteurEstInsuffisant() throws Exception {
        MarcheEnergie marche = new MarcheEnergie(new PrixFixeCommunautaire(0.20));
        MembreCommunaute vendeur = membre(5);
        MembreCommunaute acheteur = membre(0);
        Offre vente = offre(vendeur, TypeOffre.VENTE, 300, 0.10);
        Offre achat = offre(acheteur, TypeOffre.ACHAT, 300, 0.30);
        marche.soumettreOffre(vente);
        marche.soumettreOffre(achat);

        List<Transaction> cycle = marche.matcher(zone(500), INSTANT);

        assertEquals(1, cycle.size());
        assertEquals(StatutTransaction.ANNULEE, cycle.get(0).getStatut());
        assertEquals(5, vendeur.getSolde(), 1e-9);
        assertEquals(0, acheteur.getSolde(), 1e-9);
        assertEquals(300, vente.getQuantite(), 1e-9);
        assertEquals(300, achat.getQuantite(), 1e-9);
    }

    @Test
    void calculeLePrixAvecChacuneDesStrategies() throws Exception {
        MembreCommunaute vendeur = membre(0);
        MembreCommunaute acheteur = membre(10);
        Offre vente = offre(vendeur, TypeOffre.VENTE, 2, 0.10);
        Offre achat = offre(acheteur, TypeOffre.ACHAT, 2, 0.30);
        List<Offre> ventes = List.of(vente);
        List<Offre> achats = List.of(achat);

        assertEquals(0.25, new PrixFixeCommunautaire(0.25)
                .calculerPrix(ventes, achats, INSTANT), 1e-9);
        assertEquals(0.30, new EnchereMeilleurPrix()
                .calculerPrix(ventes, achats, INSTANT), 1e-9);
        assertEquals(0.20, new TarificationDynamique(0.20)
                .calculerPrix(ventes, achats, INSTANT), 1e-9);
    }

    @Test
    void refuseUneOffreNulleEpuiseeOuDejaDeposee() throws Exception {
        MarcheEnergie marche = new MarcheEnergie(new PrixFixeCommunautaire(0.15));
        assertThrows(OffreInvalideException.class, () -> marche.soumettreOffre(null));

        Offre epuisee = offre(membre(0), TypeOffre.VENTE, 3, 0.10);
        epuisee.reduireQuantite(3);
        assertThrows(OffreInvalideException.class, () -> marche.soumettreOffre(epuisee));

        Offre vente = offre(membre(0), TypeOffre.VENTE, 3, 0.10);
        marche.soumettreOffre(vente);
        assertThrows(OffreInvalideException.class, () -> marche.soumettreOffre(vente));
        assertEquals(List.of(vente), marche.getOffresVente());
    }

    @Test
    void retirerUneOffreRetourneSiElleEtaitDansLeCarnet() throws Exception {
        MarcheEnergie marche = new MarcheEnergie(new PrixFixeCommunautaire(0.15));
        Offre vente = offre(membre(0), TypeOffre.VENTE, 3, 0.10);
        Offre achat = offre(membre(10), TypeOffre.ACHAT, 3, 0.20);
        marche.soumettreOffre(vente);
        marche.soumettreOffre(achat);

        assertTrue(marche.retirerOffre(vente));
        assertTrue(marche.retirerOffre(achat));
        assertFalse(marche.retirerOffre(vente));
        assertTrue(marche.getOffresVente().isEmpty());
        assertTrue(marche.getDemandesAchat().isEmpty());
    }

    @Test
    void sertDabordLesVendeursLesMoinsChersPuisLesAcheteursLesPlusOffrants() throws Exception {
        MarcheEnergie marcheVendeurs = new MarcheEnergie(new PrixFixeCommunautaire(0.15));
        MembreCommunaute vendeurCher = membre(100);
        MembreCommunaute vendeurAbordable = membre(100);
        MembreCommunaute acheteur = membre(100);
        Offre venteChere = offre(vendeurCher, TypeOffre.VENTE, 4, 0.14);
        Offre venteAbordable = offre(vendeurAbordable, TypeOffre.VENTE, 4, 0.10);
        marcheVendeurs.soumettreOffre(venteChere);
        marcheVendeurs.soumettreOffre(venteAbordable);
        marcheVendeurs.soumettreOffre(offre(acheteur, TypeOffre.ACHAT, 6, 0.20));

        List<Transaction> cycleVendeurs = marcheVendeurs.matcher(zone(100), INSTANT);
        assertEquals(2, cycleVendeurs.size());
        assertEquals(vendeurAbordable, cycleVendeurs.get(0).getVendeur());
        assertEquals(vendeurCher, cycleVendeurs.get(1).getVendeur());
        assertEquals(2, venteChere.getQuantite(), 1e-9);

        MarcheEnergie marcheAcheteurs = new MarcheEnergie(new PrixFixeCommunautaire(0.15));
        MembreCommunaute acheteurModeste = membre(100);
        MembreCommunaute acheteurOffrant = membre(100);
        MembreCommunaute vendeur = membre(100);
        marcheAcheteurs.soumettreOffre(offre(acheteurModeste, TypeOffre.ACHAT, 4, 0.16));
        marcheAcheteurs.soumettreOffre(offre(acheteurOffrant, TypeOffre.ACHAT, 4, 0.20));
        marcheAcheteurs.soumettreOffre(offre(vendeur, TypeOffre.VENTE, 5, 0.10));

        List<Transaction> cycleAcheteurs = marcheAcheteurs.matcher(zone(100), INSTANT);
        assertEquals(2, cycleAcheteurs.size());
        assertEquals(acheteurOffrant, cycleAcheteurs.get(0).getAcheteur());
        assertEquals(acheteurModeste, cycleAcheteurs.get(1).getAcheteur());
        assertEquals(1, cycleAcheteurs.get(1).getQuantite(), 1e-9);
    }

    @Test
    void accepteLesLimitesEgalesMaisRespecteLePrixDeTransaction() throws Exception {
        MarcheEnergie marche = new MarcheEnergie(new PrixFixeCommunautaire(0.15));
        marche.soumettreOffre(offre(membre(100), TypeOffre.VENTE, 3, 0.15));
        marche.soumettreOffre(offre(membre(100), TypeOffre.ACHAT, 3, 0.15));
        assertEquals(1, marche.matcher(zone(100), INSTANT).size());

        MarcheEnergie prixTropBas = new MarcheEnergie(new PrixFixeCommunautaire(0.05));
        prixTropBas.soumettreOffre(offre(membre(100), TypeOffre.VENTE, 3, 0.10));
        prixTropBas.soumettreOffre(offre(membre(100), TypeOffre.ACHAT, 3, 0.20));
        assertTrue(prixTropBas.matcher(zone(100), INSTANT).isEmpty());

        MarcheEnergie prixTropHaut = new MarcheEnergie(new PrixFixeCommunautaire(0.25));
        prixTropHaut.soumettreOffre(offre(membre(100), TypeOffre.VENTE, 3, 0.10));
        prixTropHaut.soumettreOffre(offre(membre(100), TypeOffre.ACHAT, 3, 0.20));
        assertTrue(prixTropHaut.matcher(zone(100), INSTANT).isEmpty());
    }

    @Test
    void tarificationDynamiqueEstUtiliseePendantLappariement() throws Exception {
        MarcheEnergie marche = new MarcheEnergie(new TarificationDynamique(0.10));
        marche.soumettreOffre(offre(membre(100), TypeOffre.VENTE, 10, 0.10));
        marche.soumettreOffre(offre(membre(100), TypeOffre.ACHAT, 15, 0.20));

        List<Transaction> cycle = marche.matcher(zone(100), INSTANT);

        assertEquals(1, cycle.size());
        assertEquals(0.15, cycle.getFirst().getPrix(), 1e-9);
    }

    @Test
    void historiqueConserveLesTransactionsExecuteesEtAnnulees() throws Exception {
        MarcheEnergie marche = new MarcheEnergie(new PrixFixeCommunautaire(0.20));
        List<Transaction> executee = new java.util.ArrayList<>();
        marche.soumettreOffre(offre(membre(100), TypeOffre.VENTE, 1, 0.10));
        marche.soumettreOffre(offre(membre(100), TypeOffre.ACHAT, 1, 0.30));
        executee.addAll(marche.matcher(zone(10), INSTANT));

        marche.soumettreOffre(offre(membre(100), TypeOffre.VENTE, 300, 0.10));
        marche.soumettreOffre(offre(membre(0), TypeOffre.ACHAT, 300, 0.30));
        List<Transaction> annulee = marche.matcher(zone(500), INSTANT.plusHours(1));

        assertEquals(2, marche.getTransactions().size());
        assertEquals(StatutTransaction.EXECUTEE, executee.getFirst().getStatut());
        assertEquals(StatutTransaction.ANNULEE, annulee.getFirst().getStatut());
        assertEquals(marche.getTransactions(), java.util.stream.Stream.concat(
                executee.stream(), annulee.stream()).toList());
    }
}
