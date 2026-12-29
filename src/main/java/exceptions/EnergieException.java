package exceptions;

/**
 * Racine de toutes les exceptions métier de la communauté énergétique.
 * Exception vérifiée : l'appelant est obligé de la gérer ou de la déclarer.
 */
public abstract class EnergieException extends Exception {

    /**
     * Crée une exception métier.
     *
     * @param message description de l'erreur
     */
    protected EnergieException(String message) {
        super(message);
    }

    /**
     * Crée une exception métier provoquée par une autre erreur.
     *
     * @param message description de l'erreur
     * @param cause   erreur d'origine
     */
    protected EnergieException(String message, Throwable cause) {
        super(message, cause);
    }
}