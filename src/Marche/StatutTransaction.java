package Marche;

/** Cycle de vie d'une {@link Transaction}. */

public enum StatutTransaction {
    PROPOSEE, ACCEPTEE, EXECUTEE, ANNULEE,
    REJETEE_RESEAU;    /** Flux refusé car il dépasse la capacité de la ZoneReseau. */

    /** @return true si aucun changement de statut n'est plus possible. */
    public boolean estFinal() {
        return this == EXECUTEE || this == ANNULEE || this == REJETEE_RESEAU;
    }
}
