package membres;

import commun.JeuDeTest;
import contrats.Contrat;
import equipements.Batterie;
import equipements.Equipement;
import equipements.PanneauSolaire;
import equipements.VehiculeElectriqueV2G;
import exceptions.OffreInvalideException;
import exceptions.SoldeInsuffisantException;
import interfaces.Producteur;
import interfaces.Stockable;
import marche.Offre;
import marche.TypeOffre;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reseau.Position;
import reseau.ZoneReseau;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static commun.JeuDeTest.DELTA;
import static commun.JeuDeTest.MIDI;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de {@link MembreCommunaute}. Le membre utilisé a 100 € et peut descendre jusqu'à -20 €.
 */
class MembreCommunauteTest {

    /** MembreCommunaute est abstraite, il faut une sous-classe. On peut y choisir le découvert. */
    private static final class MembreDeTest extends MembreCommunaute {
        MembreDeTest(Position position, Contrat contrat, double solde, double seuil) {
            super(position, contrat, solde, seuil);
        }
    }

    private static final Position ORIGINE = new Position(0, 0);

    private MembreCommunaute membre;
    private MembreCommunaute voisin;

    @BeforeEach
    void setUp() {
        membre = new MembreDeTest(ORIGINE, JeuDeTest.contratValide(), 100, -20);
        voisin = JeuDeTest.membre(100);
    }

    // --- Création ---

    @Test
    @DisplayName("À la création : attributs conservés, historiques et listes vides")
    void etatInitial() {
        Contrat contrat = JeuDeTest.contratValide();
        MembreCommunaute m = new MembreDeTest(ORIGINE, contrat, 100, -20);
        assertSame(ORIGINE, m.getPosition());
        assertSame(contrat, m.getContrat());
        assertEquals(100.0, m.getSolde(), DELTA);
        assertEquals(-20.0, m.getSeuilDecouvert(), DELTA);
        assertTrue(m.getHistConso().isEmpty());
        assertTrue(m.getHistProd().isEmpty());
        assertTrue(m.getEquipements().isEmpty());
        assertTrue(m.getOffresActives().isEmpty());
    }

    @Test
    @DisplayName("Le constructeur refuse une position ou un contrat absent, un seuil positif, un solde sous le seuil")
    void constructeurRefuseParametresInvalides() {
        Contrat contrat = JeuDeTest.contratValide();
        assertThrows(IllegalArgumentException.class, () -> new MembreDeTest(null, contrat, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new MembreDeTest(ORIGINE, null, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new MembreDeTest(ORIGINE, contrat, 10, 1));
        assertThrows(IllegalArgumentException.class, () -> new MembreDeTest(ORIGINE, contrat, -20.01, -20));
    }

    @Test
    @DisplayName("Le contrat peut être remplacé, mais pas supprimé")
    void changementDeContrat() {
        Contrat nouveau = JeuDeTest.contratValide();
        membre.setContrat(nouveau);
        assertSame(nouveau, membre.getContrat());
        assertThrows(IllegalArgumentException.class, () -> membre.setContrat(null));
        assertSame(nouveau, membre.getContrat());
    }

    // --- Solde ---

    @Test
    @DisplayName("Crédit, puis débit jusqu'au seuil de découvert exactement")
    void creditEtDebit() throws SoldeInsuffisantException {
        membre.mettreAJourSolde(50);
        assertEquals(150.0, membre.getSolde(), DELTA);
        membre.mettreAJourSolde(-170);
        assertEquals(-20.0, membre.getSolde(), DELTA);
    }

    @Test
    @DisplayName("Sous le seuil : exception détaillée, et solde inchangé")
    void debitSousLeSeuil() {
        SoldeInsuffisantException e = assertThrows(SoldeInsuffisantException.class,
                () -> membre.mettreAJourSolde(-121));
        assertEquals(100.0, e.getSolde(), DELTA);
        assertEquals(-121.0, e.getMontant(), DELTA);
        assertEquals(-20.0, e.getSeuilDecouvert(), DELTA);
        assertEquals(100.0, membre.getSolde(), DELTA);
    }

    // --- Historiques ---

    @Test
    @DisplayName("Deux enregistrements au même instant s'additionnent (plusieurs équipements)")
    void historiqueCumule() {
        membre.ajouterHistorique(MIDI, 2, 5);
        membre.ajouterHistorique(MIDI, 1.5, 0);
        assertEquals(1, membre.getHistConso().size());
        assertEquals(3.5, membre.getHistConso().get(MIDI).doubleValue(), DELTA);
        assertEquals(5.0, membre.getHistProd().get(MIDI).doubleValue(), DELTA);
    }

    @Test
    @DisplayName("L'historique est rangé par ordre chronologique")
    void historiqueChronologique() {
        membre.ajouterHistorique(MIDI.plusHours(1), 1, 0);
        membre.ajouterHistorique(MIDI, 1, 0);
        List<LocalDateTime> instants = new ArrayList<>(membre.getHistConso().keySet());
        assertEquals(List.of(MIDI, MIDI.plusHours(1)), instants);
    }

    @Test
    @DisplayName("Instant absent ou valeur négative : refusés, sans rien enregistrer")
    void historiqueRefuse() {
        assertThrows(IllegalArgumentException.class, () -> membre.ajouterHistorique(null, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> membre.ajouterHistorique(MIDI, -1, 1));
        assertThrows(IllegalArgumentException.class, () -> membre.ajouterHistorique(MIDI, 1, -1));
        assertTrue(membre.getHistConso().isEmpty());
        assertTrue(membre.getHistProd().isEmpty());
    }

    // --- Équipements ---

    @Test
    @DisplayName("La recherche par type fonctionne avec une classe comme avec une interface")
    void equipementsParType() {
        ZoneReseau zone = JeuDeTest.zone(1000);
        Equipement panneau = new PanneauSolaire("panneau", zone, 5, 10, 0.2);
        Equipement batterie = new Batterie("batterie", zone, 10, 0, 5, 0.9);
        Equipement voiture = new VehiculeElectriqueV2G("voiture", zone, 50, 0, 7, 0.9, 10);
        membre.ajouterEquipement(panneau);
        membre.ajouterEquipement(batterie);
        membre.ajouterEquipement(voiture);

        assertEquals(List.of(panneau, batterie, voiture), membre.getEquipements());
        assertEquals(List.of(batterie), membre.getEquipementsParType(Batterie.class));
        // La voiture est à la fois un stockage et un producteur.
        assertEquals(List.of(panneau, voiture), membre.getEquipementsParType(Producteur.class));
        assertEquals(List.of(batterie, voiture), membre.getEquipementsParType(Stockable.class));
        assertThrows(IllegalArgumentException.class, () -> membre.ajouterEquipement(null));
    }

    // --- Négociation ---

    @Test
    @DisplayName("Une offre proposée devient active, disparaît une fois retirée ; retirer une offre inconnue est refusé")
    void proposerPuisRetirer() throws OffreInvalideException {
        Offre offre = new Offre(membre, TypeOffre.VENTE, 3, 0.12);
        membre.proposerOffre(offre);
        assertEquals(List.of(offre), membre.getOffresActives());
        membre.retirerOffre(offre);
        assertTrue(membre.getOffresActives().isEmpty());
        Offre jamaisProposee = new Offre(membre, TypeOffre.VENTE, 3, 0.12);
        assertThrows(OffreInvalideException.class, () -> membre.retirerOffre(jamaisProposee));
    }

    @Test
    @DisplayName("Une offre épuisée par le marché n'est plus active")
    void offreEpuiseePlusActive() throws OffreInvalideException {
        Offre offre = new Offre(membre, TypeOffre.VENTE, 3, 0.12);
        membre.proposerOffre(offre);
        offre.reduireQuantite(3);
        assertTrue(membre.getOffresActives().isEmpty());
    }

    @Test
    @DisplayName("Un membre ne propose que ses propres offres")
    void proposerOffreRefusee() throws OffreInvalideException {
        Offre offreDuVoisin = new Offre(voisin, TypeOffre.VENTE, 3, 0.12);
        assertThrows(OffreInvalideException.class, () -> membre.proposerOffre(null));
        assertThrows(OffreInvalideException.class, () -> membre.proposerOffre(offreDuVoisin));
        assertTrue(membre.getOffresActives().isEmpty());
    }

    @Test
    @DisplayName("Un membre ne peut pas accepter sa propre offre")
    void accepterSaPropreOffre() throws OffreInvalideException {
        Offre propre = new Offre(membre, TypeOffre.VENTE, 3, 0.12);
        assertThrows(OffreInvalideException.class, () -> membre.accepterOffre(null));
        assertThrows(OffreInvalideException.class, () -> membre.accepterOffre(propre));
    }

    @Test
    @DisplayName("Accepter une vente exige de pouvoir la payer ; accepter un achat, non")
    void accepterVenteSelonSolde() throws OffreInvalideException {
        // Il peut dépenser 100 + 20 = 120 €, donc acheter 240 kWh à 0,50 €.
        Offre abordable = new Offre(voisin, TypeOffre.VENTE, 240, 0.50);
        Offre tropChere = new Offre(voisin, TypeOffre.VENTE, 242, 0.50);
        assertDoesNotThrow(() -> membre.accepterOffre(abordable));
        assertThrows(SoldeInsuffisantException.class, () -> membre.accepterOffre(tropChere));
        // Pour un achat c'est lui qui est payé, donc pas besoin de vérifier son solde.
        Offre demande = new Offre(voisin, TypeOffre.ACHAT, 1000, 1);
        assertDoesNotThrow(() -> membre.accepterOffre(demande));
    }

    // --- Encapsulation et identité ---

    @Test
    @DisplayName("Les collections renvoyées ne sont pas modifiables de l'extérieur")
    void collectionsProtegees() {
        assertThrows(UnsupportedOperationException.class, () -> membre.getHistConso().put(MIDI, 1.0));
        assertThrows(UnsupportedOperationException.class, () -> membre.getHistProd().put(MIDI, 1.0));
        assertThrows(UnsupportedOperationException.class, () -> membre.getEquipements().add(null));
        assertThrows(UnsupportedOperationException.class, () -> membre.getOffresActives().add(null));
    }

    @Test
    @DisplayName("Deux membres aux mêmes caractéristiques restent deux membres différents")
    void identite() {
        MembreCommunaute jumeau = new MembreDeTest(ORIGINE, membre.getContrat(), 100, -20);
        assertTrue(membre.equals(membre));
        assertNotEquals(membre, jumeau);
        assertFalse(membre.equals((Object) "un texte"));
        assertEquals(membre.getId().hashCode(), membre.hashCode());
    }
}
