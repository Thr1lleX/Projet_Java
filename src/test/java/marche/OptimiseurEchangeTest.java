package marche;

import commun.JeuDeTest;
import exceptions.EnergieException;
import membres.MembreCommunaute;
import membres.ProsommateurResidentiel;
import org.junit.jupiter.api.Test;
import reseau.ConditionsEnvironnementales;
import reseau.Position;
import reseau.ZoneReseau;

import java.util.List;

import static commun.JeuDeTest.DELTA;
import static commun.JeuDeTest.MIDI;
import static org.junit.jupiter.api.Assertions.*;

class OptimiseurEchangeTest {

    /** 10 % de pertes par km, pour que la distance se voie bien. */
    private final ZoneReseau zone = new ZoneReseau(100, 0.1, new ConditionsEnvironnementales(0, 0, 15));
    private final MarcheEnergie marche = new MarcheEnergie(new PrixFixeCommunautaire(0.15));
    private final MembreCommunaute vendeur = membre(0);
    private final MembreCommunaute proche = membre(1);
    private final MembreCommunaute loin = membre(5);

    private static MembreCommunaute membre(double x) {
        return new ProsommateurResidentiel(new Position(x, 0), JeuDeTest.contratValide(), 100, 2);
    }

    private void deposer(MembreCommunaute membre, TypeOffre type, double quantite, double prix)
            throws EnergieException {
        marche.soumettreOffre(new Offre(membre, type, quantite, prix), MIDI);
    }

    /** Le vendeur n'a que 3 kWh, et c'est le membre éloigné qui paie le plus. */
    private List<Transaction> echangerAvecPeuDEnergie() throws EnergieException {
        deposer(vendeur, TypeOffre.VENTE, 3, 0.10);
        deposer(proche, TypeOffre.ACHAT, 10, 0.20);
        deposer(loin, TypeOffre.ACHAT, 10, 0.25);
        return marche.matcher(zone, MIDI);
    }

    @Test
    void parDefautCeluiQuiPaieLePlusEstServi() throws EnergieException {
        List<Transaction> cycle = echangerAvecPeuDEnergie();

        assertEquals(1, cycle.size());
        assertSame(loin, cycle.getFirst().getAcheteur());
        assertEquals(1.5, cycle.getFirst().getQuantite(), DELTA); // 5 km : la moitié est perdue
    }

    @Test
    void lesPertesSontPlusFaiblesAvecLeVoisin() throws EnergieException {
        marche.getOptimiseur().changerStrategie(new AppariementParPertes());
        List<Transaction> cycle = echangerAvecPeuDEnergie();

        assertEquals(1, cycle.size());
        assertSame(proche, cycle.getFirst().getAcheteur());
        assertEquals(2.7, cycle.getFirst().getQuantite(), DELTA); // 1 km : 10 % de pertes
    }

    @Test
    void lEquiteFaitPasserCeluiQuiNaRienEu() throws EnergieException {
        marche.getOptimiseur().changerStrategie(new AppariementParEquite());

        // Personne n'a encore rien échangé : c'est le prix qui départage.
        assertSame(loin, echangerAvecPeuDEnergie().getFirst().getAcheteur());

        viderLeCarnet();
        assertSame(proche, echangerAvecPeuDEnergie().getFirst().getAcheteur());

        // proche a maintenant reçu 2,7 kWh et loin 1,5 kWh.
        viderLeCarnet();
        assertSame(loin, echangerAvecPeuDEnergie().getFirst().getAcheteur());
    }

    /** Comme le fait EtapeMarche à la fin de chaque heure. */
    private void viderLeCarnet() {
        for (Offre offre : List.copyOf(marche.getDemandesAchat())) {
            marche.retirerOffre(offre);
        }
    }

    @Test
    void uneTransactionAnnuleeNeComptePasDansLequite() throws EnergieException {
        Transaction annulee = new Transaction(MIDI, 50, 0.15, vendeur, proche);
        annulee.setStatut(StatutTransaction.ANNULEE);
        Transaction faite = new Transaction(MIDI, 1, 0.15, vendeur, loin);
        faite.setStatut(StatutTransaction.ACCEPTEE);
        faite.setStatut(StatutTransaction.EXECUTEE);

        Offre vente = new Offre(vendeur, TypeOffre.VENTE, 3, 0.10);
        Offre achatLoin = new Offre(loin, TypeOffre.ACHAT, 1, 0.25);
        Offre achatProche = new Offre(proche, TypeOffre.ACHAT, 1, 0.20);
        List<Paire> paires = new OptimiseurEchange(new AppariementParEquite())
                .proposer(List.of(vente), List.of(achatLoin, achatProche), List.of(annulee, faite));

        assertSame(achatProche, paires.getFirst().achat());
    }

    @Test
    void laStrategieEstObligatoire() {
        assertThrows(IllegalArgumentException.class, () -> new OptimiseurEchange(null));
        assertThrows(IllegalArgumentException.class, () -> marche.getOptimiseur().changerStrategie(null));
        assertInstanceOf(AppariementParPrix.class, marche.getOptimiseur().getStrategie());
    }
}
