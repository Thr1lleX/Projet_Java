package simulation;

import marche.Transaction;
import membres.MembreCommunaute;
import reseau.AlerteReseau;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.List;

/** Résultats produits par l'étape de marché pour un cycle horaire. */
public final class ResultatMarcheHoraire implements Serializable {

    /** Début de l'heure décrite. */
    private final LocalDateTime instant;
    /** Transactions créées pendant l'heure, tous statuts confondus. */
    private final List<Transaction> transactions;
    /** Alertes émises pendant l'heure. */
    private final List<AlerteReseau> alertes;
    /** Énergie restée sans acheteur, par membre, en kWh. */
    private final Map<MembreCommunaute, Double> excedentsNonVendus;
    /** Énergie restée sans vendeur, par membre, en kWh. */
    private final Map<MembreCommunaute, Double> deficitsNonCouverts;
    /** Membres écartés du marché parce que leur contrat n'est pas valide. */
    private final List<MembreCommunaute> membresAvecContratExpire;
    /** Offres manuelles refusées. */
    private final List<OffreRefusee> offresRefusees;

    /**
     * Crée un résultat sans résidu ni contrat invalide.
     *
     * @param instant      début de l'heure décrite
     * @param transactions transactions créées pendant l'heure
     * @param alertes      alertes émises pendant l'heure
     * @throws IllegalArgumentException si un paramètre est nul
     */
    public ResultatMarcheHoraire(LocalDateTime instant,
                                 List<Transaction> transactions,
                                 List<AlerteReseau> alertes) {
        this(instant, transactions, alertes, Map.of(), Map.of(), List.of());
    }

    /**
     * Crée un résultat sans offre refusée.
     *
     * @param instant                  début de l'heure décrite
     * @param transactions             transactions créées pendant l'heure
     * @param alertes                  alertes émises pendant l'heure
     * @param excedentsNonVendus       énergie restée sans acheteur, par membre (kWh)
     * @param deficitsNonCouverts      énergie restée sans vendeur, par membre (kWh)
     * @param membresAvecContratExpire membres écartés, contrat non valide
     * @throws IllegalArgumentException si un paramètre est nul ou si un résidu est invalide
     */
    public ResultatMarcheHoraire(LocalDateTime instant,
                                 List<Transaction> transactions,
                                 List<AlerteReseau> alertes,
                                 Map<MembreCommunaute, Double> excedentsNonVendus,
                                 Map<MembreCommunaute, Double> deficitsNonCouverts,
                                 List<MembreCommunaute> membresAvecContratExpire) {
        this(instant, transactions, alertes, excedentsNonVendus, deficitsNonCouverts,
                membresAvecContratExpire, List.of());
    }

    /**
     * Crée un résultat complet. Les collections sont copiées.
     *
     * @param instant                  début de l'heure décrite
     * @param transactions             transactions créées pendant l'heure
     * @param alertes                  alertes émises pendant l'heure
     * @param excedentsNonVendus       énergie restée sans acheteur, par membre (kWh)
     * @param deficitsNonCouverts      énergie restée sans vendeur, par membre (kWh)
     * @param membresAvecContratExpire membres écartés, contrat non valide
     * @param offresRefusees           offres manuelles refusées
     * @throws IllegalArgumentException si un paramètre est nul ou si un résidu est invalide
     */
    public ResultatMarcheHoraire(LocalDateTime instant,
                                 List<Transaction> transactions,
                                 List<AlerteReseau> alertes,
                                 Map<MembreCommunaute, Double> excedentsNonVendus,
                                 Map<MembreCommunaute, Double> deficitsNonCouverts,
                                 List<MembreCommunaute> membresAvecContratExpire,
                                 List<OffreRefusee> offresRefusees) {
        if (instant == null) throw new IllegalArgumentException("Instant obligatoire");
        if (transactions == null || alertes == null || excedentsNonVendus == null
                || deficitsNonCouverts == null || membresAvecContratExpire == null
                || offresRefusees == null) {
            throw new IllegalArgumentException("Données du résultat obligatoires");
        }
        this.instant = instant;
        this.transactions = List.copyOf(transactions);
        this.alertes = List.copyOf(alertes);
        this.excedentsNonVendus = copierResidus(excedentsNonVendus);
        this.deficitsNonCouverts = copierResidus(deficitsNonCouverts);
        this.membresAvecContratExpire = List.copyOf(membresAvecContratExpire);
        this.offresRefusees = List.copyOf(offresRefusees);
    }

    /** {@return le début de l'heure décrite} */
    public LocalDateTime getInstant() { return instant; }

    /** {@return les transactions de l'heure, tous statuts confondus (non modifiable)} */
    public List<Transaction> getTransactions() { return transactions; }

    /** {@return les alertes de l'heure (non modifiable)} */
    public List<AlerteReseau> getAlertes() { return alertes; }

    /** {@return l'énergie restée sans acheteur, par membre, en kWh (non modifiable)} */
    public Map<MembreCommunaute, Double> getExcedentsNonVendus() { return excedentsNonVendus; }

    /** {@return l'énergie restée sans vendeur, par membre, en kWh (non modifiable)} */
    public Map<MembreCommunaute, Double> getDeficitsNonCouverts() { return deficitsNonCouverts; }

    /** {@return les membres écartés, contrat non valide (non modifiable)} */
    public List<MembreCommunaute> getMembresAvecContratExpire() { return membresAvecContratExpire; }

    /** {@return les offres manuelles refusées pendant l'heure (non modifiable)} */
    public List<OffreRefusee> getOffresRefusees() { return offresRefusees; }

    /** Vérifie les résidus, positifs et finis, et en fait une copie non modifiable. */
    private static Map<MembreCommunaute, Double> copierResidus(
            Map<MembreCommunaute, Double> residus) {
        for (Map.Entry<MembreCommunaute, Double> entree : residus.entrySet()) {
            if (entree.getKey() == null || entree.getValue() == null
                    || !Double.isFinite(entree.getValue()) || entree.getValue() < 0) {
                throw new IllegalArgumentException("Résidu invalide");
            }
        }
        return java.util.Collections.unmodifiableMap(new java.util.LinkedHashMap<>(residus));
    }
}
