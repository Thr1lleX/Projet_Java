package simulation;

import membres.MembreCommunaute;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Prévoit la production et la consommation des 24 prochaines heures.
 * <p>
 * La méthode est simple : pour prévoir 14 h, on fait la moyenne de ce qui s'est passé à 14 h tous
 * les jours déjà simulés. Il faut donc au moins 24 heures d'historique.
 * <p>
 * <b>Limites :</b> un appareil utilisé un seul jour (le lave-linge) est étalé sur tous les jours de
 * la moyenne. Les batteries et les voitures ne sont pas prévues, parce que leur charge dépend
 * de ce qui reste et pas de l'heure.
 */
public final class PrevisionEnergie {

    /** Nombre d'heures prévues, et historique minimal. */
    private static final int HEURES_PAR_JOUR = 24;

    /** Simulation dont on lit l'historique. */
    private final GestionnaireCommunaute gestionnaire;

    /**
     * Crée une prévision.
     *
     * @param gestionnaire simulation dont on lit l'historique
     * @throws IllegalArgumentException si le gestionnaire est nul
     */
    public PrevisionEnergie(GestionnaireCommunaute gestionnaire) {
        if (gestionnaire == null) {
            throw new IllegalArgumentException("Gestionnaire obligatoire");
        }
        this.gestionnaire = gestionnaire;
    }

    /**
     * Prévoit les 24 prochaines heures d'un membre, à partir de l'instant courant.
     *
     * @param membre membre de la communauté
     * @return une prévision par heure, dans l'ordre
     * @throws IllegalArgumentException si le membre a moins de 24 heures d'historique
     */
    public List<PrevisionHoraire> prevoir(MembreCommunaute membre) {
        // Une case par heure de la journée : totaux, puis nombre de valeurs pour la moyenne.
        double[] productions = new double[HEURES_PAR_JOUR];
        double[] consommations = new double[HEURES_PAR_JOUR];
        int[] nombres = new int[HEURES_PAR_JOUR];
        int total = 0;

        for (BilanHoraire bilanHoraire : gestionnaire.getHistBilans()) {
            BilanMembre bilan = bilanHoraire.getBilansParMembre().get(membre);
            if (bilan != null) { // null si le membre n'était pas encore arrivé
                int heure = bilanHoraire.getInstant().getHour();
                productions[heure] += bilan.production();
                consommations[heure] += bilan.consommation();
                nombres[heure]++;
                total++;
            }
        }
        if (total < HEURES_PAR_JOUR) {
            throw new IllegalArgumentException(
                    "Prévision impossible : il faut au moins un jour simulé pour chaque membre");
        }

        List<PrevisionHoraire> previsions = new ArrayList<>();
        for (int i = 0; i < HEURES_PAR_JOUR; i++) {
            LocalDateTime instant = gestionnaire.getInstantCourant().plusHours(i);
            int heure = instant.getHour();
            previsions.add(new PrevisionHoraire(instant,
                    productions[heure] / nombres[heure],
                    consommations[heure] / nombres[heure]));
        }
        return previsions;
    }

    /**
     * Prévoit les 24 prochaines heures de toute la communauté, en additionnant les membres.
     *
     * @return une prévision par heure, dans l'ordre
     * @throws IllegalArgumentException s'il n'y a aucun membre, ou si l'un d'eux a moins de 24
     *                                  heures d'historique
     */
    public List<PrevisionHoraire> prevoirCommunaute() {
        if (gestionnaire.getMembres().isEmpty()) {
            throw new IllegalArgumentException("Aucun membre dans la communauté, ajoutez-en un d'abord");
        }
        double[] productions = new double[HEURES_PAR_JOUR];
        double[] consommations = new double[HEURES_PAR_JOUR];
        for (MembreCommunaute membre : gestionnaire.getMembres()) {
            List<PrevisionHoraire> previsions = prevoir(membre);
            for (int i = 0; i < HEURES_PAR_JOUR; i++) {
                productions[i] += previsions.get(i).production();
                consommations[i] += previsions.get(i).consommation();
            }
        }

        List<PrevisionHoraire> communaute = new ArrayList<>();
        for (int i = 0; i < HEURES_PAR_JOUR; i++) {
            communaute.add(new PrevisionHoraire(gestionnaire.getInstantCourant().plusHours(i),
                    productions[i], consommations[i]));
        }
        return communaute;
    }
}
