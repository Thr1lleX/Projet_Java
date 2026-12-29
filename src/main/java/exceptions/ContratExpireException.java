package exceptions;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Levée lorsqu'on tente d'utiliser un contrat dont la date de fin est dépassée
 * (voir {@code Contrat#verifierValidite(LocalDate)}).
 */
public class ContratExpireException extends EnergieException {

    /** Contrat concerné. */
    private final UUID contratId;
    /** Dernier jour de validité du contrat. */
    private final LocalDate dateFin;

    /**
     * Crée l'exception.
     *
     * @param contratId identifiant du contrat
     * @param dateFin   dernier jour de validité
     */
    public ContratExpireException(UUID contratId, LocalDate dateFin) {
        super("Contrat " + contratId + " expiré depuis le " + dateFin);
        this.contratId = contratId;
        this.dateFin = dateFin;
    }

    /** {@return l'identifiant du contrat concerné} */
    public UUID getContratId() { return contratId; }

    /** {@return le dernier jour de validité du contrat} */
    public LocalDate getDateFin() { return dateFin; }
}