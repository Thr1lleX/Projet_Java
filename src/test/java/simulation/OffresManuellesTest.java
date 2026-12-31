package simulation;

import contrats.ContratFixe;
import exceptions.OffreInvalideException;
import marche.MarcheEnergie;
import marche.Offre;
import marche.PrixFixeCommunautaire;
import marche.Transaction;
import marche.TypeOffre;
import membres.MembreCommunaute;
import membres.ProsommateurResidentiel;
import org.junit.jupiter.api.Test;
import reseau.Position;
import reseau.TypeAlerte;
import reseau.ZoneReseau;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static commun.JeuDeTest.DELTA;
import static commun.JeuDeTest.MIDI;
import static commun.JeuDeTest.zone;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests des offres manuelles et des contrats expirés dans {@link EtapeMarche}. Le vendeur a
 * 5 kWh en trop, il en manque 5 à l'acheteur et le prix est de 0,20 €/kWh.
 */
class OffresManuellesTest {

    private final MembreCommunaute vendeur = membre(0.10, LocalDate.of(2026, 12, 31));
    private final MembreCommunaute acheteur = membre(0.30, LocalDate.of(2026, 12, 31));
    private final MarcheEnergie marche = new MarcheEnergie(new PrixFixeCommunautaire(0.20));

    private static MembreCommunaute membre(double tarif, LocalDate finContrat) {
        return new ProsommateurResidentiel(new Position(0, 0),
                new ContratFixe(LocalDate.of(2026, 1, 1), finContrat, tarif), 0, 1);
    }

    private static void proposer(MembreCommunaute membre, TypeOffre type, double quantite, double prix)
            throws OffreInvalideException {
        membre.proposerOffre(new Offre(membre, type, quantite, prix));
    }

    private ResultatMarcheHoraire executer(MembreCommunaute enSurplus, ZoneReseau zone) {
        Map<MembreCommunaute, BilanMembre> bilans = new LinkedHashMap<>();
        bilans.put(enSurplus, new BilanMembre(5, 0, 0, 0, 5));
        bilans.put(acheteur, new BilanMembre(0, 5, 0, 0, -5));
        return new EtapeMarche(marche).executer(new BilanHoraire(MIDI, bilans), zone);
    }

    private static List<Double> quantites(ResultatMarcheHoraire resultat) {
        return resultat.getTransactions().stream().map(Transaction::getQuantite).toList();
    }

    @Test
    void loffreAutomatiquePorteSurLeReste() throws OffreInvalideException {
        proposer(vendeur, TypeOffre.VENTE, 3, 0.15);

        ResultatMarcheHoraire resultat = executer(vendeur, zone(100));

        // L'offre automatique passe en premier, elle est moins chère (0,10 €/kWh).
        assertEquals(List.of(2.0, 3.0), quantites(resultat));
        assertTrue(resultat.getOffresRefusees().isEmpty());
    }

    @Test
    void uneOffreSansPreneurExpireALaFinDeLheure() throws OffreInvalideException {
        proposer(vendeur, TypeOffre.VENTE, 3, 0.25); // plus cher que le marché

        ResultatMarcheHoraire resultat = executer(vendeur, zone(100));

        assertEquals(List.of(2.0), quantites(resultat));
        assertEquals(3, resultat.getExcedentsNonVendus().get(vendeur), DELTA);
        assertTrue(vendeur.getOffresActives().isEmpty());
        assertTrue(marche.getOffresVente().isEmpty());
    }

    @Test
    void uneOffreTropGrandeEstRefuseeEtRemplaceeParLoffreAutomatique() throws OffreInvalideException {
        proposer(vendeur, TypeOffre.VENTE, 3, 0.10);
        proposer(vendeur, TypeOffre.VENTE, 4, 0.10); // il ne reste que 2 kWh

        ResultatMarcheHoraire resultat = executer(vendeur, zone(100));

        assertEquals(1, resultat.getOffresRefusees().size());
        assertEquals(4, resultat.getOffresRefusees().getFirst().offre().getQuantite(), DELTA);
        assertEquals(2, resultat.getOffresRefusees().getFirst().disponible(), DELTA);
        assertEquals(List.of(3.0, 2.0), quantites(resultat));
    }

    @Test
    void uneOffreDansLeMauvaisSensOuSansEnergieEstRefusee() throws OffreInvalideException {
        proposer(vendeur, TypeOffre.ACHAT, 1, 0.30);
        assertEquals(0, executer(vendeur, zone(100)).getOffresRefusees().getFirst().disponible(), DELTA);

        proposer(vendeur, TypeOffre.VENTE, 1, 0.10);
        ResultatMarcheHoraire resultat = new EtapeMarche(marche).executer(
                new BilanHoraire(MIDI, Map.of(vendeur, new BilanMembre(1, 1, 0, 0, 0))), zone(100));
        assertEquals(1, resultat.getOffresRefusees().size());
        assertTrue(vendeur.getOffresActives().isEmpty());
    }

    @Test
    void unContratExpireEmetUneAlerteParHeureBloquee() throws OffreInvalideException {
        MembreCommunaute expire = membre(0.10, LocalDate.of(2026, 6, 14));
        proposer(expire, TypeOffre.VENTE, 3, 0.10);
        ZoneReseau zone = zone(100);

        ResultatMarcheHoraire resultat = executer(expire, zone);
        executer(expire, zone);

        assertTrue(resultat.getTransactions().isEmpty());
        assertEquals(1, resultat.getAlertes().size());
        assertEquals(TypeAlerte.CONTRAT_EN_DEFAUT, resultat.getAlertes().getFirst().getType());
        assertEquals(5, resultat.getAlertes().getFirst().getFluxConcerne(), DELTA);
        assertEquals(2, zone.getAlertes().size());
        assertTrue(expire.getOffresActives().isEmpty());
    }
}
