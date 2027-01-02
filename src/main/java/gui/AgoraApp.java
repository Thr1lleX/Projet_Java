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
import equipements.Equipement;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import marche.Offre;
import marche.StatutTransaction;
import marche.TypeOffre;
import reseau.TypeAlerte;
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
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Scanner;
import java.util.function.Function;
import java.util.regex.Pattern;

/** Interface JavaFX : réutilise les actions de la console, les questions deviennent des fenêtres. */
public class AgoraApp extends Application {

    /** Ligne d'une liste de choix de la console : un numéro, puis un texte. */
    private static final Pattern OPTION = Pattern.compile("^(\\d+)\\. (.+)$");

    /** Langue affichée, français par défaut. */
    private static boolean anglais;
    /** Simulation en cours. */
    private final Session session;
    /** Texte affiché par la console et pas encore montré. */
    private final ByteArrayOutputStream tampon = new ByteArrayOutputStream();
    /** Sortie donnée à la console, qui écrit dans le tampon. */
    private final PrintStream sortie = new PrintStream(tampon, true, StandardCharsets.UTF_8);

    /** Date et heure simulées. */
    private final Label instant = new Label();
    /** Textes affichés par les actions. */
    private final TextArea journal = new TextArea();
    /** Onglet des membres. */
    private final TableView<MembreCommunaute> membres = new TableView<>();
    /** Onglet des transactions, depuis le début de la simulation. */
    private final TableView<Transaction> transactions = new TableView<>();
    /** Onglet des alertes. */
    private final ListView<String> alertes = new ListView<>();
    /** Onglet des batteries communautaires. */
    private final TableView<Batterie> batteries = new TableView<>();
    /** Onglet de la carte, avec les échanges de la dernière heure. */
    private final Pane carte = new Pane();
    /** Onglet du carnet d'ordres de la dernière heure. */
    private final TableView<Offre> carnet = new TableView<>();
    /** Onglet des courbes. */
    private final TabPane graphiques = new TabPane();

    /** Crée l'interface avec le scénario de démonstration. */
    public AgoraApp() {
        this(new Session());
    }

    private AgoraApp(Session session) {
        this.session = session;
    }

    /** Choisit le texte selon la langue affichée. */
    private static String t(String fr, String en) {
        return anglais ? en : fr;
    }

    /** Traduit un texte venu de la console ou du noyau, qui n'existent qu'en français. */
    private static String tr(String texte) {
        return anglais ? Traduction.enAnglais(texte) : texte;
    }

    @Override
    public void start(Stage stage) {
        colonne(membres, t("Membre", "Member"), session::getNom);
        colonne(membres, t("Solde (€)", "Balance (€)"), m -> "%.2f".formatted(m.getSolde()));
        colonne(membres, t("Contrat", "Contract"), m -> decrire(m.getContrat()));
        colonne(membres, t("Équipements", "Equipment"), m -> String.join(", ",
                m.getEquipements().stream().map(e -> e.getNom() + (e.estEnPanne() ? " ⚠" : "")).toList()));

        colonne(batteries, t("Batterie", "Battery"), Batterie::getNom);
        colonne(batteries, t("Charge (kWh)", "Charge (kWh)"), b -> "%.2f / %.2f".formatted(b.getEtatCharge(), b.getCapaciteEffective()));
        TableColumn<Batterie, Double> niveau = new TableColumn<>(t("Niveau", "Level"));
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
        batteries.setPlaceholder(new Label(t("Aucune batterie communautaire", "No community battery")));
        carte.widthProperty().addListener((o, a, b) -> dessinerCarte());
        carte.heightProperty().addListener((o, a, b) -> dessinerCarte());

        colonne(transactions, t("Heure", "Time"), t -> t.getHorodatage().toString());
        colonne(transactions, t("Vendeur", "Seller"), t -> session.getNom(t.getVendeur()));
        colonne(transactions, t("Acheteur", "Buyer"), t -> session.getNom(t.getAcheteur()));
        colonne(transactions, "kWh", t -> "%.2f".formatted(t.getQuantite()));
        colonne(transactions, "€/kWh", t -> "%.3f".formatted(t.getPrix()));
        colonne(transactions, t("Statut", "Status"), t -> tr(t.getStatut().toString()));

        // Un bouton par action du menu console : une action ajoutée là-bas apparaît ici.
        VBox boutons = new VBox(6);
        boutons.setPadding(new Insets(10));
        for (ActionMenu action : MenuPrincipal.actionsParDefaut()) {
            Button bouton = new Button(tr(action.libelle()));
            bouton.setMaxWidth(Double.MAX_VALUE);
            bouton.setOnAction(e -> executer(action));
            boutons.getChildren().add(bouton);
        }

        Button recharger = new Button(t("Créditer un membre (paiement)", "Credit a member (payment)"));
        recharger.setMaxWidth(Double.MAX_VALUE);
        recharger.setOnAction(e -> crediter());
        boutons.getChildren().addAll(new Separator(), recharger);

        Button panne = new Button(t("Panne / réparation d'équipement", "Break / repair equipment"));
        panne.setMaxWidth(Double.MAX_VALUE);
        panne.setOnAction(e -> basculerPanne());
        Button langue = new Button(t("English", "Français"));
        langue.setOnAction(e -> {
            anglais = !anglais;
            // Pour les nombres, et pour les boutons des fenêtres fournis par JavaFX.
            Locale.setDefault(anglais ? Locale.UK : Locale.FRANCE);
            AgoraApp vue = new AgoraApp(session);
            vue.journal.setText(journal.getText());
            vue.start(stage);
        });
        boutons.getChildren().add(panne);

        colonne(carnet, t("Membre", "Member"), o -> session.getNom(o.getMembreEmetteur()));
        colonne(carnet, t("Sens", "Side"), o -> o.getType() == TypeOffre.VENTE ? t("Vente", "Sell") : t("Achat", "Buy"));
        colonne(carnet, "kWh", o -> "%.2f".formatted(o.getQuantite()));
        colonne(carnet, t("Prix limite (€/kWh)", "Limit price (€/kWh)"), o -> "%.3f".formatted(o.getPrixLimite()));
        carnet.setPlaceholder(new Label(t("Avancez d'une heure pour remplir le carnet", "Advance one hour to fill the book")));

        journal.setEditable(false);
        journal.setStyle("-fx-font-family: monospace;");

        TabPane onglets = new TabPane(
                new Tab(t("Membres", "Members"), membres),
                new Tab(t("Batteries", "Batteries"), batteries),
                new Tab(t("Carte", "Map"), carte),
                new Tab(t("Transactions", "Transactions"), transactions),
                new Tab(t("Alertes", "Alerts"), alertes));
        onglets.getTabs().addAll(new Tab(t("Carnet d'ordres", "Order book"), carnet),
                new Tab(t("Graphiques", "Charts"), graphiques));
        onglets.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        SplitPane centre = new SplitPane(onglets, journal);
        centre.setOrientation(javafx.geometry.Orientation.VERTICAL);

        instant.setStyle("-fx-font-size: 18px; -fx-padding: 10;");
        BorderPane racine = new BorderPane(centre);
        racine.setTop(instant);
        BorderPane gauche = new BorderPane();
        ScrollPane scroll = new ScrollPane(boutons);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        gauche.setCenter(scroll);
        gauche.setBottom(langue);
        langue.setMaxWidth(Double.MAX_VALUE);
        BorderPane.setMargin(langue, new Insets(10));

        gauche.setMinWidth(300);
        racine.setLeft(gauche);

        rafraichir();
        stage.setTitle("AGORA-ÉNERGIE");
        stage.setScene(new Scene(racine, 1100, 800));
        stage.setMinHeight(600);
        stage.setMinWidth(800);
        stage.show();
    }

    private static String decrire(Contrat contrat) {
        String type = switch (contrat) {
            case ContratFixe c -> (t("Fixe", "Fixed") + ", %.3f €/kWh").formatted(c.getPrixUnitaireFixe());
            case ContratVariable c -> (t("Variable, base ", "Variable, base ") + "%.3f €/kWh").formatted(c.getPrixBase());
            case ContratCommunautaire c -> (t("Communautaire", "Community") + ", %.3f €/kWh").formatted(c.getTarifPreferentiel());
            default -> contrat.getClass().getSimpleName();
        };
        return type + t(" (jusqu'au ", " (until ") + contrat.getDateFin() + ")";
    }

    private void crediter() {
        List<MembreCommunaute> liste = session.getGestionnaire().getMembres();
        if (liste.isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, t("Aucun membre dans la communauté.", "The community has no member.")).showAndWait();
            return;
        }
        ChoiceDialog<String> choix = new ChoiceDialog<>(session.getNom(liste.getFirst()),
                liste.stream().map(session::getNom).toList());
        choix.setHeaderText(t("Quel membre a payé ?", "Which member paid?"));
        Optional<String> nom = choix.showAndWait();
        if (nom.isEmpty()) {
            return;
        }
        MembreCommunaute membre = liste.stream()
                .filter(m -> session.getNom(m).equals(nom.get())).findFirst().orElseThrow();
        TextInputDialog montant = new TextInputDialog();
        montant.setHeaderText(t("Montant payé par ", "Amount paid by ") + nom.get() + " (€)");
        montant.showAndWait().ifPresent(texte -> {
            try {
                double valeur = Double.parseDouble(texte.trim().replace(',', '.'));
                if (!Double.isFinite(valeur) || valeur <= 0) {
                    throw new NumberFormatException();
                }
                membre.mettreAJourSolde(valeur);
                journal.appendText(t("> %s crédité de %.2f €\n", "> %s credited with €%.2f\n")
                        .formatted(nom.get(), valeur));
                rafraichir();
            } catch (NumberFormatException e) {
                new Alert(Alert.AlertType.ERROR, t("Saisissez un montant positif.", "Enter a positive amount.")).showAndWait();
            } catch (SoldeInsuffisantException e) {
                new Alert(Alert.AlertType.ERROR, tr(e.getMessage())).showAndWait();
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
        var resultats = session.getGestionnaire().getHistResultats();
        if (!resultats.isEmpty()) {
            for (Transaction tr : resultats.getLast().getTransactions()) {
                if (tr.getStatut() != StatutTransaction.EXECUTEE) {
                    continue;
                }
                Position a = tr.getVendeur().getPosition(), b = tr.getAcheteur().getPosition();
                double x1 = largeur / 2 + (a.getX() - (minX + maxX) / 2) * echelle;
                double y1 = hauteur / 2 - (a.getY() - (minY + maxY) / 2) * echelle;
                double x2 = largeur / 2 + (b.getX() - (minX + maxX) / 2) * echelle;
                double y2 = hauteur / 2 - (b.getY() - (minY + maxY) / 2) * echelle;
                double angle = Math.atan2(y2 - y1, x2 - x1);
                double px = x2 - 9 * Math.cos(angle), py = y2 - 9 * Math.sin(angle);
                Polygon pointe = new Polygon(px, py,
                        px - 12 * Math.cos(angle - 0.4), py - 12 * Math.sin(angle - 0.4),
                        px - 12 * Math.cos(angle + 0.4), py - 12 * Math.sin(angle + 0.4));
                carte.getChildren().addAll(new Line(x1, y1, x2, y2), pointe,
                        new Text((x1 + x2) / 2 + 4, (y1 + y2) / 2 - 4, "%.2f kWh".formatted(tr.getQuantite())));
            }
        }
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
        carte.getChildren().add(new Text(10, 20, t("Nord en haut, positions en km", "North up, positions in km")));
    }

    /** Demande un équipement, puis le met en panne ou le répare. Une panne crée une alerte. */
    private void basculerPanne() {
        Map<String, Equipement> choix = new LinkedHashMap<>();
        for (MembreCommunaute m : session.getGestionnaire().getMembres()) {
            for (Equipement e : m.getEquipements()) {
                choix.put(session.getNom(m) + " : " + e.getNom() + " (#" + (choix.size() + 1) + ")"
                        + (e.estEnPanne() ? t(" [EN PANNE]", " [BROKEN]") : ""), e);
            }
        }
        if (choix.isEmpty()) {
            return;
        }
        ChoiceDialog<String> fenetre = new ChoiceDialog<>(choix.keySet().iterator().next(), choix.keySet());
        fenetre.setHeaderText(t("Équipement à mettre en panne ou à réparer", "Equipment to break or repair"));
        fenetre.showAndWait().ifPresent(nom -> {
            Equipement e = choix.get(nom);
            e.setEnPanne(!e.estEnPanne());
            if (e.estEnPanne()) {
                e.getZone().signalerAlerte(TypeAlerte.PANNE_EQUIPEMENT, 0,
                        session.getGestionnaire().getInstantCourant());
            }
            journal.appendText(e.getNom() + (e.estEnPanne() ? t(" : en panne\n", ": broken\n")
                    : t(" : réparé\n", ": repaired\n")));
            rafraichir();
        });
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
            journal.appendText("> " + tr(action.libelle()) + "\n" + tr(vider()) + "\n");
        } catch (NoSuchElementException e) {
            journal.appendText("> " + tr(action.libelle()) + t(" : annulé\n", ": cancelled\n"));
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.ERROR, tr(e.getMessage())).showAndWait();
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
                options.add(tr(ligne)); // le numéro ne change pas, c'est lui qu'on renvoie
            }
        }

        Optional<String> reponse;
        if (!options.isEmpty() && lignes.getLast().equals("Votre choix")) {
            ChoiceDialog<String> choix = new ChoiceDialog<>(options.getFirst(), options);
            choix.setHeaderText(tr(String.join("\n", lignes.stream()
                    .filter(l -> !OPTION.matcher(l).matches() && !l.equals("Votre choix"))
                    .toList())));
            reponse = choix.showAndWait().map(o -> o.substring(0, o.indexOf('.')));
        } else {
            TextInputDialog saisieTexte = new TextInputDialog();
            saisieTexte.setHeaderText(tr(texte));
            saisieTexte.setContentText(t("Réponse (vide = valeur entre crochets) :",
                    "Answer (empty = value in brackets):"));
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
        instant.setText(t("Instant simulé : ", "Simulated time: ") + gestionnaire.getInstantCourant().toString().replace('T', ' '));
        membres.getItems().setAll(gestionnaire.getMembres());
        membres.refresh();
        batteries.getItems().setAll(gestionnaire.getBatteriesCommunautaires());
        batteries.refresh();
        dessinerCarte();
        carnet.getItems().setAll(gestionnaire.getEtapeMarche().getDernierCarnet());
        int choisi = Math.max(0, graphiques.getSelectionModel().getSelectedIndex());
        graphiques.getTabs().setAll(Graphiques.onglets(gestionnaire, anglais));
        graphiques.getSelectionModel().select(choisi);
        transactions.getItems().clear();
        alertes.getItems().clear();
        for (var resultat : gestionnaire.getHistResultats()) {
            transactions.getItems().addAll(resultat.getTransactions());
        }
        for (AlerteReseau a : gestionnaire.getZoneReseau().getAlertes()) {
            alertes.getItems().add(a.getHorodatage() + " : " + tr(a.getType().toString())
                    + " (" + "%.2f".formatted(a.getFluxConcerne()) + " kWh)");
        }
    }

    /**
     * Lance l'interface graphique.
     *
     * @param args non utilisés
     */
    public static void main(String[] args) {
        launch(args);
    }
}
