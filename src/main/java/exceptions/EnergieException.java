package exceptions;

/**
 * Racine de toutes les exceptions métier de la communauté énergétique.
 * Exception vérifiée : l'appelant est obligé de la gérer ou de la déclarer.
 */
public abstract class EnergieException extends Exception {

    protected EnergieException(String message) {
        super(message);
    }

    protected EnergieException(String message, Throwable cause) {
        super(message, cause);
    }
}