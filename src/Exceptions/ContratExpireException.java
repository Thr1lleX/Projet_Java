package Exceptions;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Levée lorsqu'on tente d'utiliser un contrat dont la date de fin est dépassée
 * (voir {@code Contrat#verifierValidite(LocalDate)}).
 */
public class ContratExpireException extends EnergieException {

    private final UUID contratId;
    private final LocalDate dateFin;

    public ContratExpireException(UUID contratId, LocalDate dateFin) {
        super("Contrat " + contratId + " expiré depuis le " + dateFin);
        this.contratId = contratId;
        this.dateFin = dateFin;
    }

    public UUID getContratId() { return contratId; }
    public LocalDate getDateFin() { return dateFin; }
}