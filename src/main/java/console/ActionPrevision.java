package console;

import membres.MembreCommunaute;
import simulation.GestionnaireCommunaute;
import simulation.PrevisionEnergie;
import simulation.PrevisionHoraire;

import java.util.ArrayList;
import java.util.List;

/** Affiche la production et la consommation attendues pour les 24 prochaines heures. */
public final class ActionPrevision implements ActionMenu {

    /** Format d'une ligne du tableau. */
    private static final String LIGNE = "%-15s %10s %10s %10s";

    @Override
    public String libelle() {
        return "Prévoir les 24 prochaines heures";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        GestionnaireCommunaute gestionnaire = session.getGestionnaire();
        List<MembreCommunaute> membres = gestionnaire.getMembres();

        List<String> choix = new ArrayList<>();
        choix.add("Toute la communauté");
        for (MembreCommunaute membre : membres) {
            choix.add(session.getNom(membre));
        }
        int indice = Questions.choisirIndice(saisie, "Prévision pour :", choix);

        PrevisionEnergie prevision = new PrevisionEnergie(gestionnaire);
        List<PrevisionHoraire> heures;
        if (indice == 0) {
            heures = prevision.prevoirCommunaute();
        } else {
            heures = prevision.prevoir(membres.get(indice - 1)); // la ligne 0 est la communauté
        }
        afficher(saisie, heures);
    }

    private void afficher(Saisie saisie, List<PrevisionHoraire> heures) {
        saisie.afficher("Moyenne des jours déjà simulés, en kWh, sans les batteries ni les voitures.");
        saisie.afficher(LIGNE.formatted("heure", "produit", "consommé", "solde"));

        double production = 0;
        double consommation = 0;
        PrevisionHoraire pire = heures.getFirst();
        for (PrevisionHoraire heure : heures) {
            saisie.afficher(LIGNE.formatted(Affichage.instant(heure.instant()),
                    Affichage.nombre(heure.production()), Affichage.nombre(heure.consommation()),
                    Affichage.nombre(heure.solde())));
            production += heure.production();
            consommation += heure.consommation();
            if (heure.solde() < pire.solde()) {
                pire = heure;
            }
        }
        saisie.afficher(LIGNE.formatted("total", Affichage.nombre(production),
                Affichage.nombre(consommation), Affichage.nombre(production - consommation)));
        if (pire.solde() < 0) {
            saisie.afficher("Plus gros manque attendu : " + Affichage.energie(-pire.solde())
                    + " à " + Affichage.instant(pire.instant()) + ".");
        }
    }
}
