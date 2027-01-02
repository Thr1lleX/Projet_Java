package gui;

import equipements.Batterie;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Tab;
import marche.StatutTransaction;
import simulation.GestionnaireCommunaute;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Courbes d'évolution, une valeur par heure simulée. */
final class Graphiques {

    private Graphiques() {
    }

    static List<Tab> onglets(GestionnaireCommunaute g, boolean anglais) {
        XYChart.Series<Number, Number> prix = serie(anglais ? "Average price" : "Prix moyen");
        var resultats = g.getHistResultats();
        for (int h = 0; h < resultats.size(); h++) {
            var moyenne = resultats.get(h).getTransactions().stream()
                    .filter(t -> t.getStatut() == StatutTransaction.EXECUTEE)
                    .mapToDouble(t -> t.getPrix()).average();
            if (moyenne.isPresent()) {
                prix.getData().add(new XYChart.Data<>(h + 1, moyenne.getAsDouble()));
            }
        }

        XYChart.Series<Number, Number> auto = serie(anglais ? "Self-consumption" : "Autoconsommation");
        var bilans = g.getHistBilans();
        for (int h = 0; h < bilans.size(); h++) {
            double production = 0, surPlace = 0;
            for (var b : bilans.get(h).getBilansParMembre().values()) {
                production += b.production();
                surPlace += Math.min(b.production(), b.consommation());
            }
            if (production > 0) {
                auto.getData().add(new XYChart.Data<>(h + 1, 100 * surPlace / production));
            }
        }

        Map<Batterie, XYChart.Series<Number, Number>> batteries = new LinkedHashMap<>();
        var charges = g.getHistCharges();
        for (int h = 0; h < charges.size(); h++) {
            int heure = h + 1;
            charges.get(h).forEach((b, kwh) -> batteries
                    .computeIfAbsent(b, k -> serie(k.getNom()))
                    .getData().add(new XYChart.Data<>(heure, kwh)));
        }

        String x = anglais ? "Simulated hours" : "Heures simulées";
        return List.of(
                onglet(anglais ? "Prices" : "Prix", x, "€/kWh", List.of(prix)),
                onglet(anglais ? "Self-consumption" : "Autoconsommation", x, "%", List.of(auto)),
                onglet(anglais ? "Batteries" : "Batteries", x, "kWh", List.copyOf(batteries.values())));
    }

    private static XYChart.Series<Number, Number> serie(String nom) {
        XYChart.Series<Number, Number> serie = new XYChart.Series<>();
        serie.setName(nom);
        return serie;
    }

    private static Tab onglet(String titre, String x, String y, List<XYChart.Series<Number, Number>> series) {
        NumberAxis axeX = new NumberAxis();
        NumberAxis axeY = new NumberAxis();
        axeX.setLabel(x);
        axeY.setLabel(y);
        axeY.setForceZeroInRange(false);
        LineChart<Number, Number> courbe = new LineChart<>(axeX, axeY);
        courbe.setAnimated(false);
        courbe.getData().addAll(series);
        Tab tab = new Tab(titre, courbe);
        tab.setClosable(false);
        return tab;
    }
}
