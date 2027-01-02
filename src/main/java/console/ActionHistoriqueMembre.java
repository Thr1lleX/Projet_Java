package console;

import membres.MembreCommunaute;
import simulation.BilanHoraire;
import simulation.BilanMembre;

import java.util.ArrayList;
import java.util.List;

/** Affiche les bilans d'un membre sous forme de tableau, une ligne par heure. */
public final class ActionHistoriqueMembre implements ActionMenu {

    /** Format d'une ligne du tableau. */
    private static final String LIGNE = "%-15s %10s %10s %10s %10s %10s";

    @Override
    public String libelle() {
        return "Consulter l'historique énergétique d'un membre";
    }

    @Override
    public void executer(Session session, Saisie saisie) {
        MembreCommunaute membre = Questions.membre(session, saisie);
        // Si le membre est arrivé en cours de route, il n'est pas dans les premiers bilans.
        List<BilanHoraire> bilans = new ArrayList<>();
        for (BilanHoraire bilan : session.getGestionnaire().getHistBilans()) {
            if (bilan.getBilansParMembre().containsKey(membre)) {
                bilans.add(bilan);
            }
        }
        if (bilans.isEmpty()) {
            saisie.afficher("Aucune heure simulée pour ce membre.");
            return;
        }

        int debut = Questions.premiereHeure(saisie, bilans.size());
        saisie.afficher("Énergies en kWh ; marché : à vendre (+) ou à acheter (-).");
        saisie.afficher(LIGNE.formatted("heure", "produit", "consommé", "stocké", "déstocké", "marché"));
        for (int i = debut; i < bilans.size(); i++) {
            BilanHoraire bilan = bilans.get(i);
            BilanMembre b = bilan.getBilansParMembre().get(membre);
            saisie.afficher(LIGNE.formatted(Affichage.instant(bilan.getInstant()),
                    Affichage.nombre(b.production()), Affichage.nombre(b.consommation()),
                    Affichage.nombre(b.charge()), Affichage.nombre(b.decharge()),
                    Affichage.nombre(b.bilanRestant())));
        }
    }
}
