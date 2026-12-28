package simulation;

import marche.Transaction;
import membres.MembreCommunaute;
import reseau.AlerteReseau;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.List;

/** Résultats produits par l'étape de marché pour un cycle horaire. */
public final class ResultatMarcheHoraire {

    private final LocalDateTime instant;
    private final List<Transaction> transactions;
    private final List<AlerteReseau> alertes;
    private final Map<MembreCommunaute, Double> excedentsNonVendus;
    private final Map<MembreCommunaute, Double> deficitsNonCouverts;
    private final List<MembreCommunaute> membresAvecContratExpire;

    public ResultatMarcheHoraire(LocalDateTime instant,
                                 List<Transaction> transactions,
                                 List<AlerteReseau> alertes) {
        this(instant, transactions, alertes, Map.of(), Map.of(), List.of());
    }

    public ResultatMarcheHoraire(LocalDateTime instant,
                                 List<Transaction> transactions,
                                 List<AlerteReseau> alertes,
                                 Map<MembreCommunaute, Double> excedentsNonVendus,
                                 Map<MembreCommunaute, Double> deficitsNonCouverts,
                                 List<MembreCommunaute> membresAvecContratExpire) {
        if (instant == null) throw new IllegalArgumentException("Instant obligatoire");
        if (transactions == null || alertes == null || excedentsNonVendus == null
                || deficitsNonCouverts == null || membresAvecContratExpire == null) {
            throw new IllegalArgumentException("Données du résultat obligatoires");
        }
        this.instant = instant;
        this.transactions = List.copyOf(transactions);
        this.alertes = List.copyOf(alertes);
        this.excedentsNonVendus = copierResidus(excedentsNonVendus);
        this.deficitsNonCouverts = copierResidus(deficitsNonCouverts);
        this.membresAvecContratExpire = List.copyOf(membresAvecContratExpire);
    }

    public LocalDateTime getInstant() { return instant; }
    public List<Transaction> getTransactions() { return transactions; }
    public List<AlerteReseau> getAlertes() { return alertes; }
    public Map<MembreCommunaute, Double> getExcedentsNonVendus() { return excedentsNonVendus; }
    public Map<MembreCommunaute, Double> getDeficitsNonCouverts() { return deficitsNonCouverts; }
    public List<MembreCommunaute> getMembresAvecContratExpire() { return membresAvecContratExpire; }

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
