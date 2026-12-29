package exceptions;

/**
 * Levée lorsqu'une {@code Offre} viole une règle de validité : émetteur ou type absent,
 * quantité non strictement positive, prix négatif, ou offre incohérente avec le membre
 * qui la manipule.
 */
public class OffreInvalideException extends EnergieException {

    /**
     * Crée l'exception.
     *
     * @param message règle qui n'est pas respectée
     */
    public OffreInvalideException(String message) {
        super(message);
    }
}