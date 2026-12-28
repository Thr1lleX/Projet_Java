package marche;

import exceptions.ContratInvalideException;
import exceptions.DepassementCapaciteReseauException;
import exceptions.OffreInvalideException;
import exceptions.SoldeInsuffisantException;
import reseau.TypeAlerte;
import reseau.ZoneReseau;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Carnet d'ordres et appariement des offres et des demandes.
 * <p>
 * Règles d'un échange :
 * <ul>
 *   <li>les pertes en ligne sont supportées par le vendeur, payé pour l'énergie livrée ;</li>
 *   <li>l'énergie injectée, pertes comprises, occupe la capacité de la zone ;</li>
 *   <li>un échange trop grand est réduit à la capacité restante du pas de temps ;</li>
 *   <li>le contrat est contrôlé au dépôt de l'offre, puis à l'appariement.</li>
 * </ul>
 */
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

    /**
     * Dépose une offre dans le carnet.
     *
     * @param offre   offre de vente ou demande d'achat
     * @param instant instant simulé du dépôt
     * @throws OffreInvalideException   si l'offre est nulle, épuisée ou déjà dans le carnet
     * @throws ContratInvalideException si le contrat de l'émetteur n'est pas valide ce jour-là
     */
    public void soumettreOffre(Offre offre, LocalDateTime instant)
            throws OffreInvalideException, ContratInvalideException {
        if (offre == null || offre.estEpuisee()) {
            throw new OffreInvalideException("Offre nulle ou sans quantité");
        }
        if (contient(offre)) throw new OffreInvalideException("Offre déjà dans le carnet");
        offre.getMembreEmetteur().getContrat().verifierValidite(instant.toLocalDate());
        (offre.getType() == TypeOffre.VENTE ? offresVente : demandesAchat).add(offre);
    }

    /** @return true si l'offre est dans le carnet, en vente ou en achat */
    public boolean contient(Offre offre) {
        return offresVente.contains(offre) || demandesAchat.contains(offre);
    }

    /** Retire une offre du carnet ; @return true si elle y était. */
    public boolean retirerOffre(Offre offre) {
        return offresVente.remove(offre) || demandesAchat.remove(offre);
    }

    /**
     * Apparie ventes et achats compatibles : les acheteurs les plus offrants sont servis en
     * premier, chez les vendeurs les moins chers. Le cycle s'arrête dès que la capacité du
     * réseau est épuisée pour cet instant.
     *
     * @param zone    zone réseau traversée par les échanges
     * @param instant instant simulé, qui identifie le pas de temps
     * @return transactions créées pendant ce cycle (tous statuts confondus)
     */
    public List<Transaction> matcher(ZoneReseau zone, LocalDateTime instant) {
        offresVente.sort(Comparator.comparingDouble(Offre::getPrixLimite));
        demandesAchat.sort(Comparator.comparingDouble(Offre::getPrixLimite).reversed());

        List<Transaction> cycle = apparier(zone, instant);

        offresVente.removeIf(Offre::estEpuisee);
        demandesAchat.removeIf(Offre::estEpuisee);
        transactions.addAll(cycle);
        return cycle;
    }

    /** Parcourt le carnet trié et tente chaque échange possible. */
    private List<Transaction> apparier(ZoneReseau zone, LocalDateTime instant) {
        List<Transaction> cycle = new ArrayList<>();
        // Copies : un contrat non valide retire une offre du carnet pendant le parcours.
        for (Offre achat : new ArrayList<>(demandesAchat)) {
            for (Offre vente : new ArrayList<>(offresVente)) {
                if (!sontCompatibles(vente, achat)) continue;

                double prix = strategie.calculerPrix(offresVente, demandesAchat, achat, instant);
                double partLivree = 1 - zone.calculerPertes(distance(vente, achat));
                if (prix < vente.getPrixLimite() || prix > achat.getPrixLimite() || partLivree <= 0) continue;

                Transaction t = echanger(new Echange(vente, achat, prix, partLivree), zone, instant);
                cycle.add(t);
                if (t.getStatut() == StatutTransaction.REJETEE_RESEAU) return cycle; // réseau saturé
            }
        }
        return cycle;
    }

    /** @return true si les deux offres sont ouvertes, de membres différents et de prix compatibles */
    private boolean sontCompatibles(Offre vente, Offre achat) {
        return demandesAchat.contains(achat)
                && !achat.estEpuisee()
                && !vente.estEpuisee()
                && vente.getPrixLimite() <= achat.getPrixLimite()
                && !vente.getMembreEmetteur().equals(achat.getMembreEmetteur());
    }

    private static double distance(Offre vente, Offre achat) {
        return vente.getMembreEmetteur().getPosition()
                .calculerDistance(achat.getMembreEmetteur().getPosition());
    }

    /**
     * Échange envisagé entre une vente et un achat.
     *
     * @param prix       prix unitaire (€/kWh livré)
     * @param partLivree part de l'énergie injectée qui arrive chez l'acheteur, dans ]0 ; 1]
     */
    private record Echange(Offre vente, Offre achat, double prix, double partLivree) {

        /** @return énergie à injecter pour servir au mieux l'acheteur (kWh) */
        double injectionSouhaitee() {
            return Math.min(vente.getQuantite(), achat.getQuantite() / partLivree);
        }

        /** @return énergie reçue par l'acheteur pour une injection donnée (kWh) */
        double livraison(double injection) {
            return Math.min(achat.getQuantite(), injection * partLivree);
        }

        /** @return transaction PROPOSEE portant sur l'énergie livrée */
        Transaction proposer(double injection, LocalDateTime instant) {
            return new Transaction(instant, livraison(injection), prix,
                    vente.getMembreEmetteur(), achat.getMembreEmetteur());
        }
    }

    /** Contrôle les contrats, puis la capacité, puis règle l'échange. */
    private Transaction echanger(Echange echange, ZoneReseau zone, LocalDateTime instant) {
        double souhaitee = echange.injectionSouhaitee();

        // Les deux contrats sont toujours contrôlés, pour signaler chaque membre en défaut.
        boolean venteEnRegle = contratEnRegle(echange.vente(), souhaitee, zone, instant);
        boolean achatEnRegle = contratEnRegle(echange.achat(), souhaitee, zone, instant);
        if (!venteEnRegle || !achatEnRegle) {
            Transaction annulee = echange.proposer(souhaitee, instant);
            annulee.setStatut(StatutTransaction.ANNULEE);
            return annulee;
        }

        double admise = reduireALaCapacite(souhaitee, zone, instant);
        if (admise <= ZoneReseau.TOLERANCE_KWH) {
            Transaction rejetee = echange.proposer(souhaitee, instant);
            rejetee.setStatut(StatutTransaction.REJETEE_RESEAU);
            return rejetee;
        }

        Transaction t = echange.proposer(admise, instant);
        t.setStatut(StatutTransaction.ACCEPTEE);
        regler(t, echange, admise, zone);
        return t;
    }

    /**
     * Contrôle le contrat de l'émetteur au moment de l'échange. S'il n'est pas valide,
     * une alerte est enregistrée et l'offre quitte le carnet, pour ne pas échouer à
     * chaque cycle suivant.
     */
    private boolean contratEnRegle(Offre offre, double flux, ZoneReseau zone, LocalDateTime instant) {
        try {
            offre.getMembreEmetteur().getContrat().verifierValidite(instant.toLocalDate());
            return true;
        } catch (ContratInvalideException e) {
            zone.signalerAlerte(TypeAlerte.CONTRAT_EN_DEFAUT, flux, instant);
            retirerOffre(offre);
            return false;
        }
    }

    /** @return injection demandée si elle passe, sinon la capacité restante de la zone (kWh) */
    private static double reduireALaCapacite(double injection, ZoneReseau zone, LocalDateTime instant) {
        try {
            zone.verifierCapacite(injection, instant);
            return injection;
        } catch (DepassementCapaciteReseauException e) {
            return e.getCapaciteDisponible();
        }
    }

    /** Déplace l'argent et l'énergie ; annule la transaction si l'acheteur ne peut pas payer. */
    private static void regler(Transaction t, Echange echange, double injection, ZoneReseau zone) {
        try {
            t.getAcheteur().mettreAJourSolde(-t.getMontant());
            t.getVendeur().mettreAJourSolde(t.getMontant());
            echange.vente().reduireQuantite(injection);
            echange.achat().reduireQuantite(t.getQuantite());
            zone.enregistrerFlux(injection, t.getHorodatage());
            t.setStatut(StatutTransaction.EXECUTEE);
        } catch (SoldeInsuffisantException | OffreInvalideException e) {
            t.setStatut(StatutTransaction.ANNULEE);
        }
    }

    public List<Offre> getOffresVente() { return Collections.unmodifiableList(offresVente); }
    public List<Offre> getDemandesAchat() { return Collections.unmodifiableList(demandesAchat); }
    public List<Transaction> getTransactions() { return Collections.unmodifiableList(transactions); }
}
