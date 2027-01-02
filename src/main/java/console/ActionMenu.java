package console;

/**
 * Action proposée dans le menu de la console. Une classe par action : ajouter une
 * fonctionnalité revient à écrire une classe et à l'inscrire dans
 * {@link MenuPrincipal#actionsParDefaut()}.
 */
public interface ActionMenu {

    /** {@return le texte affiché dans le menu} */
    String libelle();

    /**
     * Exécute l'action. Une saisie refusée par le noyau métier peut être signalée par une
     * {@link IllegalArgumentException} : le menu affiche son message et continue.
     *
     * @param session simulation en cours
     * @param saisie  échanges avec l'utilisateur, en lecture comme en affichage
     */
    void executer(Session session, Saisie saisie);
}
