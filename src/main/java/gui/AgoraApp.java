package gui;

import contrats.Contrat;
import contrats.ContratCommunautaire;
import contrats.ContratFixe;
import contrats.ContratVariable;
import equipements.Batterie;
import exceptions.SoldeInsuffisantException;
import javafx.scene.shape.Circle;
import javafx.scene.text.Text;
import reseau.Position;
import java.util.LinkedHashMap;
import java.util.Map;
import console.ActionMenu;
import console.MenuPrincipal;
import console.Saisie;
import console.Session;
import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import marche.Transaction;
import membres.MembreCommunaute;
import reseau.AlerteReseau;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Scanner;
import java.util.function.Function;
import java.util.regex.Pattern;

/** Interface JavaFX : réutilise les actions de la console, les questions deviennent des fenêtres. */
public class AgoraApp extends Application {

    private static final Pattern OPTION = Pattern.compile("^(\\d+)\\. (.+)$");

    private final Session session = new Session();
    /** Texte affiché par la console et pas encore montré. */
    private final ByteArrayOutputStream tampon = new ByteArrayOutputStream();
    private final PrintStream sortie = new PrintStream(tampon, true, StandardCharsets.UTF_8);

    private final Label instant = new Label();
    private final TextArea journal = new TextArea();
    private final TableView<MembreCommunaute> membres = new TableView<>();
    private final TableView<Transaction> transactions = new TableView<>();
    private final ListView<String> alertes = new ListView<>();

    private final TableView<Batterie> batteries = new TableView<>();
    private final Pane carte = new Pane();

    @Override
    public void start(Stage stage) {
        colonne(membres, "Membre", session::getNom);
        colonne(membres, "Solde (€)", m -> "%.2f".formatted(m.getSolde()));
        colonne(membres, "Contrat", m -> decrire(m.getContrat()));
        colonne(membres, "Équipements", m -> String.join(", ",
                m.getEquipements().stream().map(e -> e.getNom()).toList()));

        colonne(batteries, "Batterie", Batterie::getNom);
        colonne(batteries, "Charge (kWh)", b -> "%.2f / %.2f".formatted(b.getEtatCharge(), b.getCapaciteEffective()));
        TableColumn<Batterie, Double> niveau = new TableColumn<>("Niveau");
        niveau.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(
                c.getValue().getEtatCharge() / c.getValue().getCapaciteEffective()));
        niveau.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(Double taux, boolean vide) {
                super.updateItem(taux, vide);
                setGraphic(vide || taux == null ? null : new ProgressBar(taux));
            }
        });
        batteries.getColumns().add(niveau);
        batteries.setPlaceholder(new Label("Aucune batterie communautaire"));
        carte.widthProperty().addListener((o, a, b) -> dessinerCarte());
        carte.heightProperty().addListener((o, a, b) -> dessinerCarte());

        colonne(transactions, "Heure", t -> t.getHorodatage().toString());
        colonne(transactions, "Vendeur", t -> session.getNom(t.getVendeur()));
        colonne(transactions, "Acheteur", t -> session.getNom(t.getAcheteur()));
        colonne(transactions, "kWh", t -> "%.2f".formatted(t.getQuantite()));
        colonne(transactions, "€/kWh", t -> "%.3f".formatted(t.getPrix()));
        colonne(transactions, "Statut", t -> t.getStatut().toString());

        // Un bouton par action du menu console : une action ajoutée là-bas apparaît ici.
        VBox boutons = new VBox(6);
        boutons.setPadding(new Insets(10));
        for (ActionMenu action : MenuPrincipal.actionsParDefaut()) {
            Button bouton = new Button(action.libelle());
            bouton.setMaxWidth(Double.MAX_VALUE);
            bouton.setOnAction(e -> executer(action));
            boutons.getChildren().add(bouton);
        }

        Button recharger = new Button("Créditer un membre (paiement)");
        recharger.setMaxWidth(Double.MAX_VALUE);
        recharger.setOnAction(e -> crediter());
        boutons.getChildren().addAll(new Separator(), recharger);

        journal.setEditable(false);
        journal.setStyle("-fx-font-family: monospace;");

        TabPane onglets = new TabPane(
                new Tab("Membres", membres),
                new Tab("Batteries", batteries),
                new Tab("Carte", carte),
                new Tab("Transactions", transactions),
                new Tab("Alertes", alertes));
        onglets.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        SplitPane centre = new SplitPane(onglets, journal);
        centre.setOrientation(javafx.geometry.Orientation.VERTICAL);

        instant.setStyle("-fx-font-size: 18px; -fx-padding: 10;");
        BorderPane racine = new BorderPane(centre);
        racine.setTop(instant);
        ScrollPane gauche = new ScrollPane(boutons);
        gauche.setFitToWidth(true);
        gauche.setMinWidth(300);
        racine.setLeft(gauche);

        rafraichir();
        stage.setTitle("AGORA-ÉNERGIE");
        stage.setScene(new Scene(racine, 1100, 700));
        stage.show();
    }

    private static String decrire(Contrat contrat) {
        String type = switch (contrat) {
            case ContratFixe c -> "Fixe, %.3f €/kWh".formatted(c.getPrixUnitaireFixe());
            case ContratVariable c -> "Variable, base %.3f €/kWh".formatted(c.getPrixBase());
            case ContratCommunautaire c -> "Communautaire, %.3f €/kWh".formatted(c.getTarifPreferentiel());
            default -> contrat.getClass().getSimpleName();
        };
        return type + " (jusqu'au " + contrat.getDateFin() + ")";
    }

    private void crediter() {
        List<MembreCommunaute> liste = session.getGestionnaire().getMembres();
        if (liste.isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, "Aucun membre dans la communauté.").showAndWait();
            return;
        }
        ChoiceDialog<String> choix = new ChoiceDialog<>(session.getNom(liste.getFirst()),
                liste.stream().map(session::getNom).toList());
        choix.setHeaderText("Quel membre a payé ?");
        Optional<String> nom = choix.showAndWait();
        if (nom.isEmpty()) {
            return;
        }
        MembreCommunaute membre = liste.stream()
                .filter(m -> session.getNom(m).equals(nom.get())).findFirst().orElseThrow();
        TextInputDialog montant = new TextInputDialog();
        montant.setHeaderText("Montant payé par " + nom.get() + " (€)");
        montant.showAndWait().ifPresent(texte -> {
            try {
                double valeur = Double.parseDouble(texte.trim().replace(',', '.'));
                if (!Double.isFinite(valeur) || valeur <= 0) {
                    throw new NumberFormatException();
                }
                membre.mettreAJourSolde(valeur);
                journal.appendText("> %s crédité de %.2f €\n".formatted(nom.get(), valeur));
                rafraichir();
            } catch (NumberFormatException e) {
                new Alert(Alert.AlertType.ERROR, "Saisissez un montant positif.").showAndWait();
            } catch (SoldeInsuffisantException e) {
                new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
            }
        });
    }

    /** Place les membres selon leur position, le nord en haut, avec la même échelle sur les deux axes. */
    private void dessinerCarte() {
        carte.getChildren().clear();
        // Les membres au même endroit partagent un point et une étiquette.
        Map<String, List<String>> noms = new LinkedHashMap<>();
        Map<String, Position> points = new LinkedHashMap<>();
        for (MembreCommunaute m : session.getGestionnaire().getMembres()) {
            Position p = m.getPosition();
            String cle = p.getX() + ";" + p.getY();
            points.put(cle, p);
            noms.computeIfAbsent(cle, k -> new ArrayList<>()).add(session.getNom(m));
        }
        if (points.isEmpty()) {
            return;
        }
        double minX = points.values().stream().mapToDouble(Position::getX).min().orElse(0);
        double maxX = points.values().stream().mapToDouble(Position::getX).max().orElse(0);
        double minY = points.values().stream().mapToDouble(Position::getY).min().orElse(0);
        double maxY = points.values().stream().mapToDouble(Position::getY).max().orElse(0);
        double largeur = carte.getWidth(), hauteur = carte.getHeight();
        double echelle = Math.max(0, Math.min((largeur - 200) / Math.max(maxX - minX, 0.1),
                (hauteur - 100) / Math.max(maxY - minY, 0.1)));
        points.forEach((cle, p) -> {
            double x = largeur / 2 + (p.getX() - (minX + maxX) / 2) * echelle;
            double y = hauteur / 2 - (p.getY() - (minY + maxY) / 2) * echelle;
            // Étiquette centrée sous le point, pour ne pas recouvrir le voisin de droite.
            Text texte = new Text(String.join(", ", noms.get(cle))
                    + "\n(" + p.getX() + " ; " + p.getY() + ")");
            texte.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
            texte.setX(x - texte.getLayoutBounds().getWidth() / 2);
            texte.setY(y + 22);
            carte.getChildren().addAll(new Circle(x, y, 7, javafx.scene.paint.Color.SEAGREEN), texte);
        });
        carte.getChildren().add(new Text(10, 20, "Nord en haut, positions en km"));
    }

    private static <T> void colonne(TableView<T> table, String titre, Function<T, String> valeur) {
        TableColumn<T, String> colonne = new TableColumn<>(titre);
        colonne.setCellValueFactory(c -> new SimpleStringProperty(valeur.apply(c.getValue())));
        table.getColumns().add(colonne);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    private void executer(ActionMenu action) {
        tampon.reset();
        // Saisie neuve à chaque action : après une annulation, le Scanner est terminé.
        Saisie saisie = new Saisie(new Scanner(this::demander), sortie);
        try {
            action.executer(session, saisie);
            journal.appendText("> " + action.libelle() + "\n" + vider() + "\n");
        } catch (NoSuchElementException e) {
            journal.appendText("> " + action.libelle() + " : annulé\n");
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
        rafraichir();
    }

    /** Appelée par le Scanner quand la console attend une réponse : ouvre une fenêtre. */
    private int demander(CharBuffer cible) throws IOException {
        String texte = vider().strip();
        List<String> lignes = texte.lines().toList();
        List<String> options = new ArrayList<>();
        for (String ligne : lignes) {
            var m = OPTION.matcher(ligne);
            if (m.matches()) {
                options.add(ligne);
            }
        }

        Optional<String> reponse;
        if (!options.isEmpty() && lignes.getLast().equals("Votre choix")) {
            ChoiceDialog<String> choix = new ChoiceDialog<>(options.getFirst(), options);
            choix.setHeaderText(String.join("\n", lignes.stream()
                    .filter(l -> !OPTION.matcher(l).matches() && !l.equals("Votre choix"))
                    .toList()));
            reponse = choix.showAndWait().map(o -> o.substring(0, o.indexOf('.')));
        } else {
            TextInputDialog saisieTexte = new TextInputDialog();
            saisieTexte.setHeaderText(texte);
            saisieTexte.setContentText("Réponse (vide = valeur entre crochets) :");
            reponse = saisieTexte.showAndWait();
        }

        if (reponse.isEmpty()) {
            throw new IOException("Saisie annulée");
        }
        String ligne = reponse.get() + "\n";
        cible.put(ligne);
        return ligne.length();
    }

    private String vider() {
        String texte = tampon.toString(StandardCharsets.UTF_8).replace("\r", "");
        tampon.reset();
        return texte;
    }

    private void rafraichir() {
        var gestionnaire = session.getGestionnaire();
        instant.setText("Instant simulé : " + gestionnaire.getInstantCourant().toString().replace('T', ' '));
        membres.getItems().setAll(gestionnaire.getMembres());
        membres.refresh();
        batteries.getItems().setAll(gestionnaire.getBatteriesCommunautaires());
        batteries.refresh();
        dessinerCarte();
        transactions.getItems().clear();
        alertes.getItems().clear();
        for (var resultat : gestionnaire.getHistResultats()) {
            transactions.getItems().addAll(resultat.getTransactions());
            for (AlerteReseau a : resultat.getAlertes()) {
                alertes.getItems().add(a.getHorodatage() + " : " + a.getType()
                        + " (" + "%.2f".formatted(a.getFluxConcerne()) + " kWh)");
            }
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}