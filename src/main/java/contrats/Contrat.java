package contrats;

import exceptions.ContratInvalideException;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Contrat d'énergie d'un membre. Chaque sous-classe redéfinit {@link #calculerFacture}.
 */
public abstract class Contrat implements Serializable {

    /** Identifiant unique, généré à la création. */
    private final UUID id;
    /** Premier jour de validité, inclus. */
    private final LocalDate dateDebut;
    /** Dernier jour de validité, inclus. */
    private final LocalDate dateFin;

    /**
     * Crée un contrat valable du premier au dernier jour inclus.
     *
     * @param dateDebut premier jour de validité
     * @param dateFin   dernier jour de validité, pas avant {@code dateDebut}
     * @throws IllegalArgumentException si une date est nulle ou si la fin précède le début
     */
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

    /** {@return l'identifiant du contrat} */
    public UUID getId() { return id; }

    /** {@return le premier jour de validité} */
    public LocalDate getDateDebut() { return dateDebut; }

    /** {@return le dernier jour de validité} */
    public LocalDate getDateFin() { return dateFin; }

    /**
     * Indique si le contrat est expiré.
     *
     * @param date date à contrôler
     * @return {@code true} si la date est postérieure au dernier jour de validité
     */
    public boolean estExpire(LocalDate date) {
        return date.isAfter(dateFin);
    }

    /**
     * Vérifie que le contrat est valide à cette date (premier et dernier jour compris).
     *
     * @param date date à contrôler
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

    /**
     * Contrôle commun aux sous-classes : la quantité facturée ne peut pas être négative.
     *
     * @param quantiteKwh énergie facturée, en kWh
     * @throws IllegalArgumentException si la quantité est négative
     */
    protected void verifierQuantite(double quantiteKwh) {
        if (quantiteKwh < 0) throw new IllegalArgumentException("Quantité négative interdite");
    }
}
