package console;

import exceptions.ContratInvalideException;
import exceptions.OffreInvalideException;
import marche.Offre;
import marche.TypeOffre;
import membres.MembreCommunaute;
import simulation.BilanHoraire;
import simulation.BilanMembre;
import simulation.GestionnaireCommunaute;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Passe une offre à la main pour la prochaine heure.
 * <p>
 * Au moment de la saisie, on ne sait pas encore combien d'énergie le membre aura. On compare
 * donc avec l'heure d'avant et on affiche juste un avertissement. La vraie vérification se fait
 * pendant la simulation, dans {@link simulation.EtapeMarche}.
 */
public final class ActionPasserOffre implements ActionMenu {

    /** Quantité minimale (kWh). */
    private static final double QUANTITE_MIN = 0.01;
    /** Quantité proposée quand on n'a rien de mieux (kWh). */
    private static final double QUANTITE_DEFAUT = 1;

    @Override
    public String libelle() {
        return "Passer une offre sur le marché";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        MembreCommunaute membre = Questions.membre(session, saisie);
        LocalDateTime instant = session.getGestionnaire().getInstantCourant();
        double prixContrat = prixContrat(session, membre, instant);

        TypeOffre type;
        String texteSens;
        String questionPrix;
        if (Questions.choisirIndice(saisie, "Sens de l'offre :", List.of("vente", "achat")) == 0) {
            type = TypeOffre.VENTE;
            texteSens = "une vente";
            questionPrix = "Prix minimal (€/kWh livré)";
        } else {
            type = TypeOffre.ACHAT;
            texteSens = "un achat";
            questionPrix = "Prix maximal (€/kWh)";
        }

        BilanMembre dernier = dernierBilan(session.getGestionnaire(), membre);
        double disponible = 0;
        if (dernier == null) {
            saisie.afficher("Aucune heure simulée pour ce membre : sa quantité disponible est inconnue.");
        } else {
            disponible = calculerDisponible(membre, type, dernier.bilanRestant());
            saisie.afficher("Disponible pour " + texteSens + " d'après l'heure précédente : "
                    + Affichage.energie(disponible) + ".");
        }

        double quantite = saisie.lireNombre("Quantité (kWh)", QUANTITE_MIN, 1e6,
                quantiteParDefaut(disponible));
        if (dernier != null && quantite > disponible) {
            saisie.afficher("Attention : l'offre sera refusée si la situation n'a pas changé.");
        }
        double prix = saisie.lireNombre(questionPrix, 0, 10, prixContrat);

        try {
            Offre offre = new Offre(membre, type, quantite, prix);
            membre.proposerOffre(offre);
        } catch (OffreInvalideException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
        saisie.afficher("Offre enregistrée pour l'heure du " + Affichage.instant(instant)
                + ". Elle expire à la fin de cette heure.");
    }

    /**
     * Prix du kWh dans le contrat du membre, qu'on propose comme prix limite.
     *
     * @throws IllegalArgumentException si le contrat n'est pas valide
     */
    private static double prixContrat(Session session, MembreCommunaute membre, LocalDateTime instant) {
        try {
            return membre.getContrat().calculerFacture(1, instant);
        } catch (ContratInvalideException e) {
            throw new IllegalArgumentException(session.getNom(membre)
                    + " ne peut pas échanger, son contrat est valable du "
                    + membre.getContrat().getDateDebut() + " au " + membre.getContrat().getDateFin(), e);
        }
    }

    /** Bilan du membre à la dernière heure simulée, {@code null} s'il n'y en a pas. */
    private static BilanMembre dernierBilan(GestionnaireCommunaute gestionnaire, MembreCommunaute membre) {
        List<BilanHoraire> bilans = gestionnaire.getHistBilans();
        if (bilans.isEmpty()) {
            return null;
        }
        BilanHoraire derniereHeure = bilans.get(bilans.size() - 1);
        return derniereHeure.getBilansParMembre().get(membre);
    }

    /**
     * Ce que le membre peut encore proposer, une fois enlevées ses offres déjà en attente (kWh).
     *
     * @param solde énergie en trop (positif) ou manquante (négatif)
     */
    private static double calculerDisponible(MembreCommunaute membre, TypeOffre type, double solde) {
        double disponible;
        if (type == TypeOffre.VENTE) {
            disponible = solde;
        } else {
            disponible = -solde;
        }
        for (Offre offre : membre.getOffresActives()) {
            if (offre.getType() == type) {
                disponible -= offre.getQuantite();
            }
        }
        if (disponible < 0) {
            return 0;
        }
        return disponible;
    }

    /** Arrondi vers le bas, sinon on proposerait un peu plus que ce qu'il a. */
    private static double quantiteParDefaut(double disponible) {
        double arrondi = Math.floor(disponible * 100) / 100;
        if (arrondi < QUANTITE_MIN) {
            return QUANTITE_DEFAUT;
        }
        return arrondi;
    }
}
