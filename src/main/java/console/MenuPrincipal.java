package console;

import simulation.PasDeTemps;

import java.util.List;

/**
 * Menu de la console : affiche les actions et exécute celle choisie, jusqu'à 0.
 */
public final class MenuPrincipal {

    /** Simulation en cours, partagée par toutes les actions. */
    private final Session session;
    /** Échanges avec l'utilisateur. */
    private final Saisie saisie;
    /** Actions proposées, numérotées à partir de 1. */
    private final List<ActionMenu> actions;

    /**
     * Crée un menu.
     *
     * @param session simulation en cours
     * @param saisie  échanges avec l'utilisateur
     * @param actions actions proposées, dans l'ordre d'affichage
     * @throws IllegalArgumentException si un paramètre est nul
     */
    public MenuPrincipal(Session session, Saisie saisie, List<ActionMenu> actions) {
        if (session == null || saisie == null || actions == null) {
            throw new IllegalArgumentException("Session, saisie et actions obligatoires");
        }
        this.session = session;
        this.saisie = saisie;
        this.actions = List.copyOf(actions);
    }

    /** {@return les actions de l'application, dans l'ordre d'affichage} */
    public static List<ActionMenu> actionsParDefaut() {
        return List.of(
                // Création
                new ActionNouvelleCommunaute(),
                new ActionAjouterMembre(),
                new ActionAjouterEquipement(),
                new ActionAjouterBatterieCommunautaire(),
                new ActionPiloterAppareil(),

                // Simulation et marché
                new ActionAvancer(PasDeTemps.HEURE),
                new ActionAvancer(PasDeTemps.JOUR),
                new ActionPasserOffre(),
                new ActionConsulterMembres(),
                new ActionHistoriqueMembre(),
                new ActionTransactions(),
                new ActionAlertes(),
                new ActionIndicateurs(),

                // Général
                new ActionChargerScenario(),
                new ActionSauvegarder(),
                new ActionReprendreSauvegarde(),

                // Extensions
                new ActionChoisirAppariement(),
                new ActionPrevision());
    }

    /**
     * Affiche le menu et exécute les actions choisies, jusqu'à ce que l'utilisateur
     * saisisse 0. Une {@link IllegalArgumentException} levée par une action est
     * affichée, puis le menu reprend.
     */
    public void lancer() {
        while (true) {
            saisie.afficher("--- Instant : " + session.getGestionnaire().getInstantCourant() + " ---");
            for (int i = 0; i < actions.size(); i++) {
                saisie.afficher((i + 1) + ". " + actions.get(i).libelle());
            }
            saisie.afficher("0. Quitter");

            int choix = saisie.lireEntier("Votre choix :", 0, actions.size());
            if (choix == 0) {
                return;
            }

            try {
                actions.get(choix - 1).executer(session, saisie);
            } catch (IllegalArgumentException e) {
                saisie.afficher("Erreur : " + e.getMessage());
            }
        }
    }
}
