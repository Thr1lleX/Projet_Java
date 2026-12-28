package marche;

import exceptions.DepassementCapaciteReseauException;
import exceptions.OffreInvalideException;
import exceptions.SoldeInsuffisantException;
import reseau.ZoneReseau;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Carnet d'ordres + appariement des offres et demandes. */
public class MarcheEnergie {

    private final List<Offre> offresVente = new ArrayList<>();
    private final List<Offre> demandesAchat = new ArrayList<>();
    private final List<Transaction> transactions = new ArrayList<>();
    private StrategieTarification strategie;

    public MarcheEnergie(StrategieTarification strategie) {
        changerStrategie(strategie);
    }

    /** Change la stratégie de tarification courante. */
    public void changerStrategie(StrategieTarification strategie) {
        if (strategie == null) throw new IllegalArgumentException("Stratégie obligatoire");
        this.strategie = strategie;
    }

    public StrategieTarification getStrategie() { return strategie; }

    /** @throws OffreInvalideException si l'offre est nulle ou épuisée */
    public void soumettreOffre(Offre offre) throws OffreInvalideException {
        if (offre == null || offre.estEpuisee()) {
            throw new OffreInvalideException("Offre nulle ou sans quantité");
        }
        List<Offre> carnet = offre.getType() == TypeOffre.VENTE ? offresVente : demandesAchat;
        if (carnet.contains(offre)) {
            throw new OffreInvalideException("Cette offre est déjà déposée dans le carnet");
        }
        carnet.add(offre);
    }

    /** Retire une offre du carnet ; @return true si elle y était. */
    public boolean retirerOffre(Offre offre) {
        return offresVente.remove(offre) || demandesAchat.remove(offre);
    }

    /**
     * Apparie ventes et achats compatibles.
     * Pour chaque couple : prix via la stratégie, vérification de capacité réseau
     * (sinon REJETEE_RESEAU), puis règlement (solde insuffisant -> ANNULEE).
     *
     * @return transactions créées pendant ce cycle (tous statuts confondus)
     */
    public List<Transaction> matcher(ZoneReseau zone, LocalDateTime instant) {
        List<Transaction> cycle = new ArrayList<>();
        offresVente.sort(Comparator.comparingDouble(Offre::getPrixLimite));
        demandesAchat.sort(Comparator.comparingDouble(Offre::getPrixLimite).reversed());

        for (Offre achat : new ArrayList<>(demandesAchat)) {
            for (Offre vente : new ArrayList<>(offresVente)) {
                if (achat.estEpuisee()) break;
                if (vente.estEpuisee()) continue;
                if (vente.getPrixLimite() > achat.getPrixLimite()) break; // ventes triées : plus aucun match
                if (vente.getMembreEmetteur().equals(achat.getMembreEmetteur())) continue;

                double prix = strategie.calculerPrix(offresVente, demandesAchat, instant);
                if (prix < vente.getPrixLimite() || prix > achat.getPrixLimite()) continue;

                double qte = Math.min(vente.getQuantite(), achat.getQuantite());
                Transaction t = new Transaction(instant, qte, prix,
                        vente.getMembreEmetteur(), achat.getMembreEmetteur());
                cycle.add(t);
                traiter(t, vente, achat, zone);
            }
        }
        offresVente.removeIf(Offre::estEpuisee);
        demandesAchat.removeIf(Offre::estEpuisee);
        transactions.addAll(cycle);
        return cycle;
    }

    private void traiter(Transaction t, Offre vente, Offre achat, ZoneReseau zone) {
        try {
            zone.verifierCapacite(t.getQuantite());
        } catch (DepassementCapaciteReseauException e) {
            t.setStatut(StatutTransaction.REJETEE_RESEAU);
            return;
        }
        t.setStatut(StatutTransaction.ACCEPTEE);
        try {
            t.getAcheteur().mettreAJourSolde(-t.getMontant());
            t.getVendeur().mettreAJourSolde(t.getMontant());
            vente.reduireQuantite(t.getQuantite());
            achat.reduireQuantite(t.getQuantite());
            t.setStatut(StatutTransaction.EXECUTEE);
        } catch (SoldeInsuffisantException | OffreInvalideException e) {
            t.setStatut(StatutTransaction.ANNULEE);
        }
    }

    public List<Offre> getOffresVente() { return Collections.unmodifiableList(offresVente); }
    public List<Offre> getDemandesAchat() { return Collections.unmodifiableList(demandesAchat); }
    public List<Transaction> getTransactions() { return Collections.unmodifiableList(transactions); }
}
