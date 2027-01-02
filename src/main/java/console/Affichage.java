package console;

import marche.StatutTransaction;
import marche.TypeOffre;
import reseau.TypeAlerte;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Mise en forme des nombres et des dates, pour avoir la même partout dans la console. */
final class Affichage {

    /** Même format que pour la saisie des dates. */
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH 'h'");

    private Affichage() {
    }

    /** Deux décimales. */
    static String nombre(double valeur) {
        double arrondi = Math.round(valeur * 100) / 100.0;
        // Le + 0.0 évite d'afficher "-0,00".
        return String.format(Locale.FRANCE, "%.2f", arrondi + 0.0);
    }

    static String energie(double kwh) {
        return nombre(kwh) + " kWh";
    }

    static String euros(double montant) {
        return nombre(montant) + " €";
    }

    /** Trois décimales ici, car les prix au kWh sont petits. */
    static String prix(double prix) {
        return String.format(Locale.FRANCE, "%.3f €/kWh", prix);
    }

    static String instant(LocalDateTime instant) {
        return instant.format(HEURE);
    }

    static String sens(TypeOffre type) {
        return type == TypeOffre.VENTE ? "vente" : "achat";
    }

    static String statut(StatutTransaction statut) {
        return switch (statut) {
            case PROPOSEE -> "proposée";
            case ACCEPTEE -> "acceptée";
            case EXECUTEE -> "exécutée";
            case ANNULEE -> "annulée";
            case REJETEE_RESEAU -> "rejetée, réseau saturé";
        };
    }

    static String alerte(TypeAlerte type) {
        return switch (type) {
            case SURCHARGE -> "surcharge du réseau";
            case PANNE_EQUIPEMENT -> "panne d'équipement";
            case CONTRAT_EN_DEFAUT -> "contrat en défaut";
        };
    }
}
