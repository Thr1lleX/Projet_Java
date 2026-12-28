package contrats;

import exceptions.ContratInvalideException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Contrat d'énergie d'un membre. Chaque sous-classe redéfinit {@link #calculerFacture}.
 */
public abstract class Contrat {

    private final UUID id;
    private final LocalDate dateDebut;
    private final LocalDate dateFin;

    protected Contrat(LocalDate dateDebut, LocalDate dateFin) {
        if (dateDebut == null || dateFin == null) {
            throw new IllegalArgumentException("Dates de début et de fin obligatoires");
        }
        if (dateFin.isBefore(dateDebut)) {
            throw new IllegalArgumentException("La date de fin précède la date de début");
        }
        this.id = UUID.randomUUID();
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
    }

    public UUID getId() { return id; }
    public LocalDate getDateDebut() { return dateDebut; }
    public LocalDate getDateFin() { return dateFin; }

    /** @return true si le contrat est expiré à la date donnée */
    public boolean estExpire(LocalDate date) {
        return date.isAfter(dateFin);
    }

    /**
     * Vérifie que le contrat est valide à la date donnée. Le premier et le dernier jour
     * font partie de la période de validité.
     * @throws ContratInvalideException si le contrat n'a pas commencé ou s'il est expiré
     */
    public void verifierValidite(LocalDate date) throws ContratInvalideException {
        if (date.isBefore(dateDebut) || estExpire(date)) {
            throw new ContratInvalideException(id, date, dateDebut, dateFin);
        }
    }

    /**
     * Calcule le montant facturé.
     * @param quantiteKwh énergie facturée (>= 0)
     * @param instant     instant de la consommation
     * @return montant en euros
     * @throws ContratInvalideException si le contrat n'est pas valide à cet instant
     */
    public abstract double calculerFacture(double quantiteKwh, LocalDateTime instant)
            throws ContratInvalideException;

    /** Contrôle commun : quantité positive. */
    protected void verifierQuantite(double quantiteKwh) {
        if (quantiteKwh < 0) throw new IllegalArgumentException("Quantité négative interdite");
    }
}
