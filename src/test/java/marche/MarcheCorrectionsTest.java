package marche;

import commun.JeuDeTest;
import contrats.ContratFixe;
import exceptions.ContratInvalideException;
import exceptions.EnergieException;
import membres.MembreCommunaute;
import membres.ProsommateurResidentiel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.AlerteReseau;
import reseau.ConditionsEnvironnementales;
import reseau.Position;
import reseau.TypeAlerte;
import reseau.ZoneReseau;

import java.util.ArrayList;
import java.util.List;

import static commun.JeuDeTest.DELTA;
import static commun.JeuDeTest.MIDI;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests des règles du marché décidées le 28/12/2026.
 * <ul>
 *   <li>Enchère : chaque acheteur paie sa propre limite.</li>
 *   <li>Capacité : partagée par tous les échanges d'un même instant ; un échange trop grand
 *       est réduit à ce qui reste disponible.</li>
 *   <li>Pertes : supportées par le vendeur, payé seulement pour l'énergie livrée. L'énergie
 *       injectée, pertes comprises, occupe la capacité.</li>
 *   <li>Contrat non valide : refusé au dépôt de l'offre, puis à l'appariement.</li>
 * </ul>
 */
class MarcheCorrectionsTest {

    private MarcheEnergie marche;

    @BeforeEach
    void setUp() {
        marche = new MarcheEnergie(new PrixFixeCommunautaire(0.15));
    }

    private Offre deposer(MembreCommunaute membre, TypeOffre type, double quantite, double prix)
            throws EnergieException {
        Offre offre = new Offre(membre, type, quantite, prix);
        marche.soumettreOffre(offre, MIDI);
        return offre;
    }

    /** @return quantités des seules transactions exécutées, dans l'ordre */
    private static List<Double> quantitesExecutees(List<Transaction> transactions) {
        List<Double> quantites = new ArrayList<>();
        for (Transaction t : transactions) {
            if (t.getStatut() == StatutTransaction.EXECUTEE) quantites.add(t.getQuantite());
        }
        return quantites;
    }

    // --- Enchère : chacun paie sa limite ---

    @Test
    @DisplayName("Enchère : deux acheteurs servis dans le même appel, chacun à sa limite")
    void enchereChacunPaieSaLimite() throws EnergieException {
        marche.changerStrategie(new EnchereMeilleurPrix());
        MembreCommunaute vendeur = JeuDeTest.membre(100);
        MembreCommunaute a = JeuDeTest.membre(100);
        MembreCommunaute b = JeuDeTest.membre(100);
        deposer(vendeur, TypeOffre.VENTE, 6, 0.10);
        deposer(a, TypeOffre.ACHAT, 3, 0.20);
        deposer(b, TypeOffre.ACHAT, 3, 0.18);

        List<Transaction> cycle = marche.matcher(JeuDeTest.zone(100), MIDI);

        assertEquals(2, cycle.size());
        assertEquals(0.20, cycle.get(0).getPrix(), DELTA);
        assertEquals(0.18, cycle.get(1).getPrix(), DELTA);
        assertEquals(99.40, a.getSolde(), DELTA);         // 3 × 0,20 = 0,60 €
        assertEquals(99.46, b.getSolde(), DELTA);         // 3 × 0,18 = 0,54 €
        assertEquals(101.14, vendeur.getSolde(), DELTA);  // 0,60 + 0,54 = 1,14 €
    }

    @Test
    @DisplayName("Enchère : si le plus offrant ne peut pas payer, le suivant est quand même servi")
    void enchereMeilleurAcheteurInsolvable() throws EnergieException {
        marche.changerStrategie(new EnchereMeilleurPrix());
        // 10 kWh × 0,20 € = 2 € : le solde passerait à -51 €, sous le seuil de -50 €.
        deposer(JeuDeTest.membre(-49), TypeOffre.ACHAT, 10, 0.20);
        MembreCommunaute suivant = JeuDeTest.membre(100);
        deposer(suivant, TypeOffre.ACHAT, 10, 0.18);
        deposer(JeuDeTest.membre(100), TypeOffre.VENTE, 10, 0.10);

        List<Transaction> cycle = marche.matcher(JeuDeTest.zone(100), MIDI);

        assertEquals(2, cycle.size());
        assertEquals(StatutTransaction.ANNULEE, cycle.get(0).getStatut());
        assertEquals(StatutTransaction.EXECUTEE, cycle.get(1).getStatut());
        assertSame(suivant, cycle.get(1).getAcheteur());
        assertEquals(98.20, suivant.getSolde(), DELTA);   // 10 × 0,18 = 1,80 €
    }

    // --- Capacité : réduire au reste disponible ---

    @Test
    @DisplayName("Un échange de 20 kWh dans une zone de 10 : 10 passent, 10 restent au carnet")
    void echangeReduitALaCapacite() throws EnergieException {
        MembreCommunaute acheteur = JeuDeTest.membre(100);
        Offre vente = deposer(JeuDeTest.membre(100), TypeOffre.VENTE, 20, 0.10);
        Offre achat = deposer(acheteur, TypeOffre.ACHAT, 20, 0.20);
        ZoneReseau zone = JeuDeTest.zone(10);

        List<Transaction> cycle = marche.matcher(zone, MIDI);

        assertEquals(List.of(10.0), quantitesExecutees(cycle));
        assertEquals(98.50, acheteur.getSolde(), DELTA);  // 10 × 0,15 = 1,50 €
        assertEquals(10.0, vente.getQuantite(), DELTA);
        assertEquals(10.0, achat.getQuantite(), DELTA);
        // La surcharge a été évitée, mais elle doit rester visible.
        assertEquals(1, zone.getAlertes().size());
        assertEquals(TypeAlerte.SURCHARGE, zone.getAlertes().get(0).getType());
        assertEquals(MIDI, zone.getAlertes().get(0).getHorodatage());
    }

    /** Dépose trois ventes et trois achats de 8 kWh, tous compatibles. */
    private void deposerTroisEchangesDeHuit() throws EnergieException {
        for (int i = 0; i < 3; i++) {
            deposer(JeuDeTest.membre(100), TypeOffre.VENTE, 8, 0.10);
            deposer(JeuDeTest.membre(100), TypeOffre.ACHAT, 8, 0.20);
        }
    }

    @Test
    @DisplayName("Trois échanges de 8 kWh, capacité 10 : 8 kWh, puis 2 kWh, puis un rejet")
    void capacitePartageeEntreEchanges() throws EnergieException {
        deposerTroisEchangesDeHuit();
        ZoneReseau zone = JeuDeTest.zone(10);

        List<Transaction> cycle = marche.matcher(zone, MIDI);

        assertEquals(List.of(8.0, 2.0), quantitesExecutees(cycle));
        // Un seul rejet : inutile de tenter les échanges suivants, le réseau est saturé.
        assertEquals(3, cycle.size());
        assertEquals(StatutTransaction.REJETEE_RESEAU, cycle.get(2).getStatut());
        // 24 kWh déposés de chaque côté, 10 échangés : il en reste 14.
        assertEquals(14.0, marche.getOffresVente().stream().mapToDouble(Offre::getQuantite).sum(), DELTA);
        assertEquals(14.0, marche.getDemandesAchat().stream().mapToDouble(Offre::getQuantite).sum(), DELTA);
    }

    // --- Pertes : supportées par le vendeur ---

    /** Zone de 100 kWh qui perd 10 % par km. */
    private static ZoneReseau zoneAvecPertes() {
        return new ZoneReseau(100, 0.1, new ConditionsEnvironnementales(0, 0, 15));
    }

    private static MembreCommunaute membreA(double km) {
        return new ProsommateurResidentiel(new Position(km, 0), JeuDeTest.contratValide(), 100, 2);
    }

    @Test
    @DisplayName("À 2 km (20 % de pertes) : 10 kWh injectés, 8 livrés, 8 payés")
    void vendeurPayePourLEnergieLivree() throws EnergieException {
        MembreCommunaute vendeur = membreA(0);
        MembreCommunaute acheteur = membreA(2);
        // Minimum de 0,14 €/kWh livré : accepté, même si 1,20 € pour 10 kWh injectés font 0,12 €/kWh.
        deposer(vendeur, TypeOffre.VENTE, 10, 0.14);
        Offre achat = deposer(acheteur, TypeOffre.ACHAT, 10, 0.20);

        List<Transaction> cycle = marche.matcher(zoneAvecPertes(), MIDI);

        assertEquals(1, cycle.size());
        assertEquals(8.0, cycle.get(0).getQuantite(), DELTA);
        assertEquals(101.20, vendeur.getSolde(), DELTA);  // 8 × 0,15 = 1,20 €
        assertEquals(98.80, acheteur.getSolde(), DELTA);
        // Le vendeur a tout injecté ; l'acheteur attend encore 2 kWh.
        assertTrue(marche.getOffresVente().isEmpty());
        assertEquals(2.0, achat.getQuantite(), DELTA);
    }

    @Test
    @DisplayName("Pour livrer les 8 kWh demandés à 2 km, le vendeur en injecte 10")
    void vendeurInjecteDavantage() throws EnergieException {
        MembreCommunaute acheteur = membreA(2);
        Offre vente = deposer(membreA(0), TypeOffre.VENTE, 20, 0.10);
        deposer(acheteur, TypeOffre.ACHAT, 8, 0.20);

        marche.matcher(zoneAvecPertes(), MIDI);

        assertTrue(marche.getDemandesAchat().isEmpty());
        assertEquals(98.80, acheteur.getSolde(), DELTA);  // 8 × 0,15 = 1,20 €
        assertEquals(10.0, vente.getQuantite(), DELTA);   // 20 - 8 / (1 - 0,2)
    }

    @Test
    @DisplayName("L'énergie injectée occupe la capacité : 10 kWh de capacité ne livrent que 8 kWh à 2 km")
    void pertesOccupentLaCapacite() throws EnergieException {
        Offre vente = deposer(membreA(0), TypeOffre.VENTE, 20, 0.10);
        deposer(membreA(2), TypeOffre.ACHAT, 20, 0.20);
        ZoneReseau zone = new ZoneReseau(10, 0.1, new ConditionsEnvironnementales(0, 0, 15));

        assertEquals(List.of(8.0), quantitesExecutees(marche.matcher(zone, MIDI)));
        assertEquals(10.0, vente.getQuantite(), DELTA);
        assertEquals(0.0, zone.capaciteRestante(MIDI), DELTA);
    }

    @Test
    @DisplayName("Trop loin (100 % de pertes) : rien n'est livré, donc rien n'est échangé ni payé")
    void pertesTotales() throws EnergieException {
        MembreCommunaute vendeur = membreA(0);
        MembreCommunaute acheteur = membreA(10);
        Offre vente = deposer(vendeur, TypeOffre.VENTE, 10, 0.10);
        Offre achat = deposer(acheteur, TypeOffre.ACHAT, 10, 0.20);

        List<Transaction> cycle = marche.matcher(zoneAvecPertes(), MIDI);

        assertTrue(quantitesExecutees(cycle).isEmpty());
        assertEquals(100.0, vendeur.getSolde(), DELTA);
        assertEquals(100.0, acheteur.getSolde(), DELTA);
        assertEquals(10.0, vente.getQuantite(), DELTA);
        assertEquals(10.0, achat.getQuantite(), DELTA);
    }

    // --- Contrat expiré ---

    /** @return membre dont le contrat se termine le jour de MIDI (jour de fin inclus) */
    private static MembreCommunaute membreEnFinDeContrat() {
        ContratFixe contrat = new ContratFixe(MIDI.toLocalDate().minusYears(1), MIDI.toLocalDate(), 0.20);
        return new ProsommateurResidentiel(new Position(0, 0), contrat, 100, 2);
    }

    /** Dépose les deux offres le dernier jour du contrat, puis apparie le lendemain. */
    private void verifierAnnulationLeLendemain(MembreCommunaute vendeur, MembreCommunaute acheteur)
            throws EnergieException {
        Offre vente = deposer(vendeur, TypeOffre.VENTE, 3, 0.10);
        Offre achat = deposer(acheteur, TypeOffre.ACHAT, 3, 0.20);
        ZoneReseau zone = JeuDeTest.zone(100);

        List<Transaction> cycle = marche.matcher(zone, MIDI.plusDays(1));

        assertEquals(1, cycle.size());
        assertEquals(StatutTransaction.ANNULEE, cycle.get(0).getStatut());
        assertEquals(100.0, vendeur.getSolde(), DELTA);
        assertEquals(100.0, acheteur.getSolde(), DELTA);
        assertEquals(3.0, vente.getQuantite(), DELTA);
        assertEquals(3.0, achat.getQuantite(), DELTA);

        assertEquals(1, zone.getAlertes().size());
        AlerteReseau alerte = zone.getAlertes().get(0);
        assertEquals(TypeAlerte.CONTRAT_EN_DEFAUT, alerte.getType());
        assertEquals(MIDI.plusDays(1), alerte.getHorodatage());
        // Seule l'offre du membre en défaut quitte le carnet : pas de nouvelle alerte ensuite.
        assertEquals(1, marche.getOffresVente().size() + marche.getDemandesAchat().size());
    }

    @Test
    @DisplayName("Contrat du vendeur expiré entre le dépôt et l'appariement : ANNULEE et alerte")
    void contratVendeurExpire() throws EnergieException {
        verifierAnnulationLeLendemain(membreEnFinDeContrat(), JeuDeTest.membre(100));
    }

    @Test
    @DisplayName("Contrat de l'acheteur expiré entre le dépôt et l'appariement : ANNULEE et alerte")
    void contratAcheteurExpire() throws EnergieException {
        verifierAnnulationLeLendemain(JeuDeTest.membre(100), membreEnFinDeContrat());
    }

    @Test
    @DisplayName("Un vendeur au contrat expiré n'empêche pas l'acheteur de se servir ailleurs")
    void contratExpireNeBloquePasLesAutres() throws EnergieException {
        MembreCommunaute vendeurEnRegle = JeuDeTest.membre(100);
        deposer(membreEnFinDeContrat(), TypeOffre.VENTE, 3, 0.10);
        deposer(vendeurEnRegle, TypeOffre.VENTE, 3, 0.12);
        deposer(JeuDeTest.membre(100), TypeOffre.ACHAT, 3, 0.20);

        List<Transaction> cycle = marche.matcher(JeuDeTest.zone(100), MIDI.plusDays(1));

        assertEquals(List.of(3.0), quantitesExecutees(cycle));
        assertEquals(100.45, vendeurEnRegle.getSolde(), DELTA);  // 3 × 0,15 = 0,45 €
    }

    @Test
    @DisplayName("Dépôt refusé dès le lendemain de la fin du contrat, carnet inchangé")
    void depotRefuseSiContratExpire() throws EnergieException {
        Offre offre = new Offre(membreEnFinDeContrat(), TypeOffre.VENTE, 3, 0.10);
        assertThrows(ContratInvalideException.class, () -> marche.soumettreOffre(offre, MIDI.plusDays(1)));
        assertTrue(marche.getOffresVente().isEmpty());
    }
}
