package console;

import membres.MembreCommunaute;
import simulation.GestionnaireCommunaute;
import simulation.IndicateursPerformance;
import simulation.TypeSuggestion;

import java.util.Map;
import java.util.Optional;

/** Affiche l'autoconsommation, les gains de chacun et les membres suggérés. */
public final class ActionIndicateurs implements ActionMenu {

    @Override
    public String libelle() {
        return "Consulter les indicateurs et les suggestions";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        GestionnaireCommunaute gestionnaire = session.getGestionnaire();
        if (gestionnaire.getHistBilans().isEmpty()) {
            saisie.afficher("Aucune heure simulée : avancez d'abord d'une heure ou d'un jour.");
            return;
        }

        IndicateursPerformance indicateurs = new IndicateursPerformance(gestionnaire);
        saisie.afficher("Autoconsommation collective : "
                + Affichage.nombre(100 * indicateurs.getTauxAutoconsommationCollective()) + " %");
        saisie.afficher("Gains grâce au marché (économies d'achat et revenus de vente) :");
        Map<MembreCommunaute, Double> gains = indicateurs.getEconomiesParMembre();
        for (MembreCommunaute membre : gains.keySet()) {
            saisie.afficher("  " + session.getNom(membre) + " : " + Affichage.euros(gains.get(membre)));
        }
        saisie.afficher("  Communauté : " + Affichage.euros(indicateurs.getEconomiesCommunaute()));

        saisie.afficher("D'après la dernière heure simulée :");
        saisie.afficher("  pour absorber un excédent : " + suggestion(session, TypeSuggestion.EXCEDENT));
        saisie.afficher("  pour combler un déficit : " + suggestion(session, TypeSuggestion.DEFICIT));
    }

    private static String suggestion(Session session, TypeSuggestion type) {
        Optional<MembreCommunaute> membre = session.getGestionnaire().suggererMembre(type);
        if (membre.isPresent()) {
            return session.getNom(membre.get());
        }
        return "personne";
    }
}
