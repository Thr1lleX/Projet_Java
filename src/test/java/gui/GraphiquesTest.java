package gui;

import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Tab;
import javafx.application.Platform;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import simulation.ScenarioDemonstration;

import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraphiquesTest {

    @BeforeAll
    static void demarreJavaFx() {
        Platform.startup(() -> { });
    }

    @Test
    void demarreLaFenetreEtInitialiseSesVues() throws Exception {
        FutureTask<Void> demarrage = new FutureTask<>(() -> {
            AgoraApp app = new AgoraApp();
            Stage stage = new Stage();
            app.start(stage);

            assertEquals("AGORA-ÉNERGIE", stage.getTitle());
            assertTrue(stage.isShowing());
            assertTrue(stage.getScene().getRoot() instanceof javafx.scene.layout.BorderPane);
            stage.hide();
            return null;
        });
        Platform.runLater(demarrage);
        demarrage.get(10, TimeUnit.SECONDS);
    }

    @Test
    void creeLesTroisOngletsVidesEnFrancais() {
        ScenarioDemonstration scenario = new ScenarioDemonstration();

        List<Tab> onglets = Graphiques.onglets(scenario.getGestionnaire(), false);

        assertEquals(List.of("Prix", "Autoconsommation", "Batteries"),
                onglets.stream().map(Tab::getText).toList());
        assertTrue(onglets.stream().noneMatch(Tab::isClosable));
        assertEquals("Heures simulées", ((LineChart<?, ?>) onglets.getFirst().getContent())
                .getXAxis().getLabel());
        assertEquals("€/kWh", ((LineChart<?, ?>) onglets.getFirst().getContent())
                .getYAxis().getLabel());
        assertTrue(((LineChart<?, ?>) onglets.getFirst().getContent()).getData().getFirst().getData().isEmpty());
        assertTrue(((LineChart<?, ?>) onglets.get(1).getContent()).getData().getFirst().getData().isEmpty());
        assertTrue(((LineChart<?, ?>) onglets.get(2).getContent()).getData().isEmpty());
    }

    @Test
    void tracePrixAutoconsommationEtNiveauDeBatterieEnAnglais() {
        ScenarioDemonstration scenario = new ScenarioDemonstration();
        scenario.simulerJournee();

        List<Tab> onglets = Graphiques.onglets(scenario.getGestionnaire(), true);

        assertEquals(List.of("Prices", "Self-consumption", "Batteries"),
                onglets.stream().map(Tab::getText).toList());
        LineChart<Number, Number> prix = chart(onglets.get(0));
        assertEquals("Simulated hours", prix.getXAxis().getLabel());
        assertEquals("€/kWh", prix.getYAxis().getLabel());
        assertEquals("Average price", prix.getData().getFirst().getName());
        assertFalse(prix.getData().getFirst().getData().isEmpty());

        LineChart<Number, Number> autoconsommation = chart(onglets.get(1));
        assertEquals("%", autoconsommation.getYAxis().getLabel());
        assertEquals("Self-consumption", autoconsommation.getData().getFirst().getName());
        assertEquals(24, autoconsommation.getData().getFirst().getData().size());

        LineChart<Number, Number> batteries = chart(onglets.get(2));
        assertEquals("kWh", batteries.getYAxis().getLabel());
        assertEquals(2, batteries.getData().size());
        assertTrue(batteries.getData().stream().allMatch(s -> s.getData().size() == 24));
        assertTrue(batteries.getData().stream().map(XYChart.Series::getName)
                .anyMatch("Batterie du quartier"::equals));
    }

    @SuppressWarnings("unchecked")
    private static LineChart<Number, Number> chart(Tab tab) {
        return (LineChart<Number, Number>) tab.getContent();
    }
}
