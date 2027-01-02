package console;

/** Remplace la simulation en cours par le scénario de démonstration. */
public final class ActionChargerScenario implements ActionMenu {

    /** Crée l'action. */
    public ActionChargerScenario() {
    }

    @Override
    public String libelle() {
        return "Recharger le scénario de démonstration";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        session.chargerScenario();
        saisie.afficher("Scénario de démonstration chargé.");
    }
}
