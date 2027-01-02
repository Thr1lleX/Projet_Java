package gui;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Utilise l'interface comme un utilisateur : on clique sur les boutons et on lit les onglets. */
class AgoraAppTest {

    private final Locale localeDepart = Locale.getDefault();
    private Stage fenetre;

    @BeforeAll
    static void demarreJavaFx() {
        JavaFxDeTest.demarrer();
    }

    @BeforeEach
    void ouvrir() throws Exception {
        fenetre = JavaFxDeTest.dansJavaFx(() -> {
            Stage stage = new Stage();
            new AgoraApp().start(stage);
            return stage;
        });
    }

    @AfterEach
    void fermer() throws Exception {
        JavaFxDeTest.dansJavaFx(() -> {
            // La langue est commune à toutes les fenêtres, il faut la remettre pour les autres tests.
            if (boutons().stream().anyMatch(b -> b.getText().equals("Français"))) {
                bouton("Français").fire();
            }
            fenetre.hide();
            return null;
        });
        Locale.setDefault(localeDepart);
    }

    @Test
    void lesBoutonsEtLeJournalSuiventLaLangue() throws Exception {
        JavaFxDeTest.dansJavaFx(() -> {
            bouton("English").fire();
            bouton("Advance one hour").fire();

            assertTrue(journal().contains("> Advance one hour"));
            assertTrue(journal().contains("production 0.07 kWh, consumption "), journal());
            assertEquals("Members", onglets().getTabs().getFirst().getText());

            bouton("Français").fire();
            bouton("Avancer d'une heure").fire();
            assertTrue(journal().contains("> Avancer d'une heure"));
            return null;
        });
    }

    @Test
    void unePanneEstSignaleeAvecSonAlertePuisReparee() throws Exception {
        JavaFxDeTest.dansJavaFx(() -> {
            validerLaProchaineFenetre();
            bouton("Panne / réparation d'équipement").fire();
            assertTrue(journal().contains(" : en panne"));
            assertEquals(1, alertes().size());
            assertTrue(alertes().getFirst().contains("PANNE_EQUIPEMENT"));

            validerLaProchaineFenetre();
            bouton("Panne / réparation d'équipement").fire();
            assertTrue(journal().contains(" : réparé"));
            assertEquals(1, alertes().size()); // une réparation n'est pas une alerte
            return null;
        });
    }

    @Test
    void uneActionAnnuleeLeDitDansLeJournal() throws Exception {
        JavaFxDeTest.dansJavaFx(() -> {
            repondreALaProchaineFenetre(ButtonType.CANCEL);
            bouton("Ajouter une batterie communautaire").fire();
            assertTrue(journal().contains("annulé"));
            assertFalse(journal().contains("ajoutée"));
            return null;
        });
    }

    /** Une fenêtre bloque le code qui l'ouvre, donc la réponse doit être programmée avant. */
    private void validerLaProchaineFenetre() {
        repondreALaProchaineFenetre(ButtonType.OK);
    }

    private void repondreALaProchaineFenetre(ButtonType reponse) {
        Platform.runLater(() -> Window.getWindows().stream()
                .filter(w -> w != fenetre && w.getScene().getRoot() instanceof DialogPane)
                .map(w -> (DialogPane) w.getScene().getRoot())
                .findFirst().orElseThrow()
                .lookupButton(reponse)
                .fireEvent(new javafx.event.ActionEvent()));
    }

    private BorderPane racine() {
        return (BorderPane) fenetre.getScene().getRoot();
    }

    private List<Button> boutons() {
        BorderPane panneauActions = (BorderPane) racine().getLeft();
        Node colonne = ((ScrollPane) panneauActions.getCenter()).getContent();
        List<Button> resultat = ((Parent) colonne).getChildrenUnmodifiable().stream()
                .filter(n -> n instanceof Button).map(n -> (Button) n).toList();
        return java.util.stream.Stream.concat(resultat.stream(), java.util.stream.Stream.of((Button) panneauActions.getBottom()))
                .toList();
    }

    private Button bouton(String texte) {
        return boutons().stream().filter(b -> b.getText().equals(texte)).findFirst()
                .orElseThrow(() -> new AssertionError("Bouton absent : " + texte));
    }

    private TabPane onglets() {
        return (TabPane) ((SplitPane) racine().getCenter()).getItems().getFirst();
    }

    private String journal() {
        return ((TextArea) ((SplitPane) racine().getCenter()).getItems().getLast()).getText();
    }

    private List<String> alertes() {
        Tab onglet = onglets().getTabs().stream().filter(t -> t.getText().equals("Alertes")).findFirst().orElseThrow();
        return ((ListView<?>) onglet.getContent()).getItems().stream().map(Object::toString).toList();
    }
}
