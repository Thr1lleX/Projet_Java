package exceptions;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Levée quand on utilise un contrat expiré ou qui n'a pas encore commencé.
 * <p>
 * Le sujet demande une exception « contrat expiré ». On utilise la même pour les deux cas,
 * puisqu'on refuse l'échange ou la facture de la même façon.
 */
public class ContratInvalideException extends EnergieException {

    /** Contrat concerné. */
    private final UUID contratId;
    /** Jour où on a voulu s'en servir. */
    private final LocalDate date;

    /**
     * Crée l'exception.
     *
     * @param contratId identifiant du contrat
     * @param date      jour où on a voulu s'en servir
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
