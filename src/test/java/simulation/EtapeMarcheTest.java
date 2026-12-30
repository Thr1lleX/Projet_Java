package simulation;

import contrats.ContratFixe;
import marche.MarcheEnergie;
import marche.PrixFixeCommunautaire;
import marche.StatutTransaction;
import membres.MembreCommunaute;
import membres.ProsommateurResidentiel;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.Position;
import reseau.ZoneReseau;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EtapeMarcheTest {

    private static final LocalDateTime INSTANT = LocalDateTime.of(2026, 6, 15, 12, 0);

    private MembreCommunaute membre(double solde, double tarif, LocalDate finContrat) {
        return new ProsommateurResidentiel(new Position(0, 0),
                new ContratFixe(LocalDate.of(2026, 1, 1), finContrat, tarif), solde, 1);
    }

    private ZoneReseau zone(double capacite) {
        return new ZoneReseau(capacite, 0, new ConditionsEnvironnementales(0, 0, 20));
    }

    private BilanHoraire bilan(Object... membreEtBilans) {
        Map<MembreCommunaute, BilanMembre> bilans = new LinkedHashMap<>();
        for (int i = 0; i < membreEtBilans.length; i += 2) {
            bilans.put((MembreCommunaute) membreEtBilans[i], (BilanMembre) membreEtBilans[i + 1]);
        }
        return new BilanHoraire(INSTANT, bilans);
    }

    @Test
    void creeEtExecuteLesOffresDepuisLesBilansPuisRetourneLeCycle() {
        MembreCommunaute vendeur = membre(0, 0.10, LocalDate.of(2026, 12, 31));
        MembreCommunaute acheteur = membre(0, 0.30, LocalDate.of(2026, 12, 31));
        MarcheEnergie marche = new MarcheEnergie(new PrixFixeCommunautaire(0.20));
        EtapeMarche etape = new EtapeMarche(marche);

        ResultatMarcheHoraire resultat = etape.executer(
                bilan(vendeur, new BilanMembre(5, 3, 0, 0, 2),
                        acheteur, new BilanMembre(2, 4, 0, 0, -2)), zone(10));

        assertEquals(INSTANT, resultat.getInstant());
        assertEquals(1, resultat.getTransactions().size());
        assertEquals(StatutTransaction.EXECUTEE, resultat.getTransactions().getFirst().getStatut());
        assertEquals(2, resultat.getTransactions().getFirst().getQuantite(), 1e-9);
        assertTrue(resultat.getAlertes().isEmpty());
        assertTrue(resultat.getExcedentsNonVendus().isEmpty());
        assertTrue(resultat.getDeficitsNonCouverts().isEmpty());
        assertTrue(resultat.getMembresAvecContratExpire().isEmpty());
        assertTrue(marche.getOffresVente().isEmpty());
        assertTrue(marche.getDemandesAchat().isEmpty());
    }

    @Test
    void retourneLesResidusNonAppariesEtNeLesGardePasDansLeCarnet() {
        MembreCommunaute vendeur = membre(0, 0.10, LocalDate.of(2026, 12, 31));
        MembreCommunaute acheteur = membre(0, 0.30, LocalDate.of(2026, 12, 31));
        EtapeMarche etape = new EtapeMarche(
                new MarcheEnergie(new PrixFixeCommunautaire(0.20)));

        ResultatMarcheHoraire resultat = etape.executer(
                bilan(vendeur, new BilanMembre(7, 2, 0, 0, 5),
                        acheteur, new BilanMembre(0, 3, 0, 0, -3)), zone(10));

        assertEquals(3, resultat.getTransactions().getFirst().getQuantite(), 1e-9);
        assertEquals(2, resultat.getExcedentsNonVendus().get(vendeur), 1e-9);
        assertEquals(0, resultat.getDeficitsNonCouverts().getOrDefault(acheteur, 0.0), 1e-9);
    }

    @Test
    void reduitLechangeALaCapaciteReseauEtRetourneLalerteDuCycle() {
        MembreCommunaute vendeur = membre(0, 0.10, LocalDate.of(2026, 12, 31));
        MembreCommunaute acheteur = membre(0, 0.30, LocalDate.of(2026, 12, 31));
        EtapeMarche etape = new EtapeMarche(
                new MarcheEnergie(new PrixFixeCommunautaire(0.20)));

        ResultatMarcheHoraire resultat = etape.executer(
                bilan(vendeur, new BilanMembre(2, 0, 0, 0, 2),
                        acheteur, new BilanMembre(0, 2, 0, 0, -2)), zone(1));

        assertEquals(StatutTransaction.EXECUTEE, resultat.getTransactions().getFirst().getStatut());
        assertEquals(1, resultat.getTransactions().getFirst().getQuantite(), 1e-9);
        assertEquals(1, resultat.getAlertes().size());
        assertEquals(1, resultat.getExcedentsNonVendus().get(vendeur), 1e-9);
        assertEquals(1, resultat.getDeficitsNonCouverts().get(acheteur), 1e-9);
    }

    @Test
    void exclutDuCycleLeMembreDontLeContratEstExpire() {
        MembreCommunaute expire = membre(0, 0.10, LocalDate.of(2026, 6, 14));
        MembreCommunaute acheteur = membre(0, 0.30, LocalDate.of(2026, 12, 31));
        EtapeMarche etape = new EtapeMarche(
                new MarcheEnergie(new PrixFixeCommunautaire(0.20)));

        ResultatMarcheHoraire resultat = etape.executer(
                bilan(expire, new BilanMembre(2, 0, 0, 0, 2),
                        acheteur, new BilanMembre(0, 2, 0, 0, -2)), zone(10));

        assertTrue(resultat.getTransactions().isEmpty());
        assertEquals(java.util.List.of(expire), resultat.getMembresAvecContratExpire());
        assertTrue(resultat.getExcedentsNonVendus().isEmpty());
        assertTrue(resultat.getDeficitsNonCouverts().containsKey(acheteur));
    }

    @Test
    void ignoreLesBilansProchesDeZeroSelonLaTolerance() {
        MembreCommunaute membre = membre(0, 0.20, LocalDate.of(2026, 12, 31));
        MarcheEnergie marche = new MarcheEnergie(new PrixFixeCommunautaire(0.20));

        ResultatMarcheHoraire resultat = new EtapeMarche(marche).executer(
                bilan(membre, new BilanMembre(1, 1, 0, 0, EtapeMarche.TOLERANCE_KWH / 2)),
                zone(10));

        assertTrue(resultat.getTransactions().isEmpty());
        assertTrue(marche.getOffresVente().isEmpty());
        assertTrue(marche.getDemandesAchat().isEmpty());
    }
}
