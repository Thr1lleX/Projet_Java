package exceptions;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Levée lorsqu'on utilise un contrat en dehors de sa période de validité : pas encore
 * commencé, ou expiré (voir {@code Contrat#verifierValidite(LocalDate)}).
 * <p>
 * Elle couvre l'exception « contrat expiré » demandée par le sujet : dans les deux cas,
 * l'appelant doit réagir de la même façon, en refusant l'échange ou la facture.
 */
public class ContratInvalideException extends EnergieException {

    /** Contrat concerné. */
    private final UUID contratId;
    /** Date à laquelle on a voulu utiliser le contrat. */
    private final LocalDate date;

    /**
     * Crée l'exception.
     *
     * @param contratId identifiant du contrat
     * @param date      date à laquelle on a voulu l'utiliser
     * @param dateDebut premier jour de validité
     * @param dateFin   dernier jour de validité
     */
    public ContratInvalideException(UUID contratId, LocalDate date, LocalDate dateDebut, LocalDate dateFin) {
        super("Contrat " + contratId + " non valide le " + date
                + " : valable du " + dateDebut + " au " + dateFin);
        this.contratId = contratId;
        this.date = date;
    }

    /** {@return identifiant du contrat concerné} */
    public UUID getContratId() { return contratId; }

    /** {@return date à laquelle on a voulu utiliser le contrat} */
    public LocalDate getDate() { return date; }
}
