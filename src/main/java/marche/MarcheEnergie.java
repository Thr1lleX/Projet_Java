package marche;

import exceptions.ContratInvalideException;
import exceptions.DepassementCapaciteReseauException;
import exceptions.OffreInvalideException;
import exceptions.SoldeInsuffisantException;
import reseau.Position;
import reseau.TypeAlerte;
import reseau.ZoneReseau;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Carnet d'ordres et appariement des offres et des demandes.
 * <p>
 * Les pertes en ligne sont à la charge du vendeur, qui n'est payé que pour l'énergie livrée.
 * Dans la capacité du réseau, on compte par contre l'énergie envoyée. Si un échange est trop
 * gros pour la place qui reste, on le réduit au lieu de le refuser. Le contrat est vérifié deux
 * fois parce qu'il peut expirer entre le dépôt de l'offre et l'échange.
 */
public class MarcheEnergie implements Serializable {

    /** Offres de vente du carnet. */
    private final List<Offre> offresVente = new ArrayList<>();
    /** Demandes d'achat du carnet. */
    private final List<Offre> demandesAchat = new ArrayList<>();
    /** Toutes les transactions créées, tous statuts confondus, dans l'ordre. */
    private final List<Transaction> transactions = new ArrayList<>();
    /** Stratégie de tarification courante. */
    private StrategieTarification strategie;
    /** Décide dans quel ordre on essaie les échanges. */
    private final OptimiseurEchange optimiseur = new OptimiseurEchange(new AppariementParPrix());

    /**
     * Crée un marché dont le carnet est vide.
     *
     * @param strategie stratégie de tarification initiale
     * @throws IllegalArgumentException si la stratégie est nulle
     */
    public MarcheEnergie(StrategieTarification strategie) {
        changerStrategie(strategie);
    }

    /**
     * Change la stratégie de tarification courante.
     *
     * @param strategie nouvelle stratégie
     * @throws IllegalArgumentException si la stratégie est nulle
     */
    public void changerStrategie(StrategieTarification strategie) {
        if (strategie == null) throw new IllegalArgumentException("Stratégie obligatoire");
        this.strategie = strategie;
    }

    /** {@return la stratégie de tarification courante} */
    public StrategieTarification getStrategie() { return strategie; }

    /** {@return l'optimiseur, qui permet de changer l'ordre des échanges} */
    public OptimiseurEchange getOptimiseur() { return optimiseur; }

    /**
     * Ajoute une offre au carnet.
     *
     * @param offre   offre de vente ou demande d'achat
     * @param instant date et heure simulées du dépôt
     * @throws OffreInvalideException   si l'offre est nulle, épuisée ou déjà dans le carnet
     * @throws ContratInvalideException si le membre n'a pas de contrat valide ce jour-là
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

    /**
     * Indique si une offre est dans le carnet, en vente ou en achat.
     *
     * @param offre offre recherchée
     * @return {@code true} si l'offre est dans le carnet
     */
    public boolean contient(Offre offre) {
        return offresVente.contains(offre) || demandesAchat.contains(offre);
    }

    /**
     * Retire une offre du carnet.
     *
     * @param offre offre à retirer
     * @return {@code true} si l'offre était dans le carnet
     */
    public boolean retirerOffre(Offre offre) {
        return offresVente.remove(offre) || demandesAchat.remove(offre);
    }

    /**
     * Fait les échanges possibles entre les offres du carnet, dans l'ordre proposé par
     * l'{@link OptimiseurEchange}, et on s'arrête quand le réseau est plein. Par défaut, ceux qui
     * paient le plus sont servis d'abord, chez les vendeurs les moins chers.
     *
     * @param zone    zone réseau où passent les échanges
     * @param instant heure simulée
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

    /** Essaie toutes les paires dans l'ordre de l'optimiseur, le carnet étant déjà trié par prix. */
    private List<Transaction> apparier(ZoneReseau zone, LocalDateTime instant) {
        List<Transaction> cycle = new ArrayList<>();
        // La liste de paires est à part : verifierContrat peut retirer une offre du carnet en route.
        List<Paire> paires = optimiseur.proposer(offresVente, demandesAchat, transactions);

        for (Paire paire : paires) {
            Offre vente = paire.vente();
            Offre achat = paire.achat();
            if (sontCompatibles(vente, achat)) {
                double prix = strategie.calculerPrix(offresVente, demandesAchat, achat, instant);
                double partLivree = calculerPartLivree(vente, achat, zone);
                boolean prixAccepte = prix >= vente.getPrixLimite() && prix <= achat.getPrixLimite();

                if (prixAccepte && partLivree > 0) {
                    Transaction t = echanger(vente, achat, prix, partLivree, zone, instant);
                    cycle.add(t);
                    if (t.getStatut() == StatutTransaction.REJETEE_RESEAU) {
                        return cycle; // plus de place dans le réseau
                    }
                }
            }
        }
        return cycle;
    }

    /** Dit si ces deux offres peuvent aller ensemble. */
    private boolean sontCompatibles(Offre vente, Offre achat) {
        if (!contient(vente) || !contient(achat)) {
            return false;
        }
        if (vente.estEpuisee() || achat.estEpuisee()) {
            return false;
        }
        if (vente.getMembreEmetteur().equals(achat.getMembreEmetteur())) {
            return false;
        }
        return vente.getPrixLimite() <= achat.getPrixLimite();
    }

    /** Part de l'énergie envoyée qui arrive vraiment chez l'acheteur, entre 0 et 1. */
    private double calculerPartLivree(Offre vente, Offre achat, ZoneReseau zone) {
        Position positionVendeur = vente.getMembreEmetteur().getPosition();
        Position positionAcheteur = achat.getMembreEmetteur().getPosition();
        double distance = positionVendeur.calculerDistance(positionAcheteur);
        return 1 - zone.calculerPertes(distance);
    }

    /**
     * Tente un échange. Quel que soit le résultat, on renvoie une transaction : c'est son
     * statut qui dit si l'échange a eu lieu.
     *
     * @param prix       prix du kWh livré (€)
     * @param partLivree part de l'énergie envoyée qui arrive, voir calculerPartLivree
     */
    private Transaction echanger(Offre vente, Offre achat, double prix, double partLivree,
                                 ZoneReseau zone, LocalDateTime instant) {
        // Il faut envoyer plus que ce que veut l'acheteur, à cause des pertes.
        double injection = achat.getQuantite() / partLivree;
        if (injection > vente.getQuantite()) {
            injection = vente.getQuantite();
        }

        // On vérifie les deux contrats même si le premier est mauvais, pour avoir les deux alertes.
        boolean contratVendeurValide = verifierContrat(vente, injection, zone, instant);
        boolean contratAcheteurValide = verifierContrat(achat, injection, zone, instant);
        if (!contratVendeurValide || !contratAcheteurValide) {
            Transaction annulee = creerTransaction(vente, achat, injection, prix, partLivree, instant);
            annulee.setStatut(StatutTransaction.ANNULEE);
            return annulee;
        }

        // Pas assez de place dans le réseau : on prend ce qui reste.
        double injectionPossible = injection;
        try {
            zone.verifierCapacite(injection, instant);
        } catch (DepassementCapaciteReseauException e) {
            injectionPossible = e.getCapaciteDisponible();
        }
        if (injectionPossible <= ZoneReseau.TOLERANCE_KWH) {
            Transaction rejetee = creerTransaction(vente, achat, injection, prix, partLivree, instant);
            rejetee.setStatut(StatutTransaction.REJETEE_RESEAU);
            return rejetee;
        }

        Transaction t = creerTransaction(vente, achat, injectionPossible, prix, partLivree, instant);
        t.setStatut(StatutTransaction.ACCEPTEE);
        regler(t, vente, achat, injectionPossible, zone);
        return t;
    }

    /** Fait le paiement et la livraison, ou annule si l'acheteur n'a pas assez d'argent. */
    private void regler(Transaction t, Offre vente, Offre achat, double injection, ZoneReseau zone) {
        try {
            // L'acheteur est débité en premier, car c'est là que ça peut échouer.
            t.getAcheteur().mettreAJourSolde(-t.getMontant());
            t.getVendeur().mettreAJourSolde(t.getMontant());
            vente.reduireQuantite(injection);
            achat.reduireQuantite(t.getQuantite());
            zone.enregistrerFlux(injection, t.getHorodatage());
            t.setStatut(StatutTransaction.EXECUTEE);
        } catch (SoldeInsuffisantException | OffreInvalideException e) {
            t.setStatut(StatutTransaction.ANNULEE);
        }
    }

    /** Crée la transaction pour une quantité envoyée donnée, en enlevant les pertes. */
    private Transaction creerTransaction(Offre vente, Offre achat, double injection, double prix,
                                         double partLivree, LocalDateTime instant) {
        double livraison = injection * partLivree;
        if (livraison > achat.getQuantite()) {
            livraison = achat.getQuantite(); // à cause des arrondis
        }
        return new Transaction(instant, livraison, injection, prix,
                vente.getMembreEmetteur(), achat.getMembreEmetteur());
    }

    /**
     * Vérifie le contrat du membre qui a déposé l'offre. S'il n'est plus bon, on crée une
     * alerte et on enlève l'offre du carnet, sinon elle ferait échouer tous les échanges
     * suivants.
     */
    private boolean verifierContrat(Offre offre, double energie, ZoneReseau zone, LocalDateTime instant) {
        try {
            offre.getMembreEmetteur().getContrat().verifierValidite(instant.toLocalDate());
            return true;
        } catch (ContratInvalideException e) {
            zone.signalerAlerte(TypeAlerte.CONTRAT_EN_DEFAUT, energie, instant);
            retirerOffre(offre);
            return false;
        }
    }

    /** {@return les offres de vente du carnet (non modifiable)} */
    public List<Offre> getOffresVente() { return Collections.unmodifiableList(offresVente); }

    /** {@return les demandes d'achat du carnet (non modifiable)} */
    public List<Offre> getDemandesAchat() { return Collections.unmodifiableList(demandesAchat); }

    /** {@return toutes les transactions créées, dans l'ordre (non modifiable)} */
    public List<Transaction> getTransactions() { return Collections.unmodifiableList(transactions); }
}
