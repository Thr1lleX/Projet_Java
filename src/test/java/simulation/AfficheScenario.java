package simulation;

import marche.StatutTransaction;
import marche.Transaction;
import membres.MembreCommunaute;

import java.util.List;

/**
 * Affiche la journée du scénario de démonstration, heure par heure. À lancer depuis
 * l'IDE : ce n'est pas un test.
 */
final class AfficheScenario {

    private AfficheScenario() {
    }

    public static void main(String[] args) {
        ScenarioDemonstration scenario = new ScenarioDemonstration();
        List<MembreCommunaute> membres = List.of(
                scenario.getMaisonSolaire(), scenario.getFamille(), scenario.getAtelier());

        System.out.println("Bilan de chaque membre avant marche, en kWh ; communautaire : + charge, - decharge");
        System.out.printf("%-5s %8s %8s %8s %8s %9s %9s %8s%n",
                "heure", "maison", "famille", "atelier", "commun.", "echanges", "voiture", "alertes");
        for (int heure = 0; heure < 24; heure++) {
            scenario.simulerHeure();
            BilanHoraire bilan = scenario.getGestionnaire().getHistBilans().getLast();
            ResultatMarcheHoraire resultat = scenario.getGestionnaire().getHistResultats().getLast();
            double echanges = resultat.getTransactions().stream()
                    .filter(t -> t.getStatut() == StatutTransaction.EXECUTEE)
                    .mapToDouble(Transaction::getQuantite).sum();
            System.out.printf("%02d h  %8.2f %8.2f %8.2f %8.2f %9.2f %9.2f %8d%n", heure,
                    restant(bilan, membres.get(0)), restant(bilan, membres.get(1)), restant(bilan, membres.get(2)),
                    bilan.getChargeCommunautaire() - bilan.getDechargeCommunautaire(),
                    echanges, scenario.getVoiture().getEtatCharge(), resultat.getAlertes().size());
        }
        System.out.printf("Soldes finaux : maison %.2f, famille %.2f, atelier %.2f (euros)%n",
                membres.get(0).getSolde(), membres.get(1).getSolde(), membres.get(2).getSolde());
    }

    private static double restant(BilanHoraire bilan, MembreCommunaute membre) {
        return bilan.getBilansParMembre().get(membre).bilanRestant();
    }
}
