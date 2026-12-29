package marche;

/** Cycle de vie d'une {@link Transaction}. */
public enum StatutTransaction {
    /** Créée, pas encore contrôlée. */
    PROPOSEE,
    /** Contrats et capacité contrôlés, règlement en attente. */
    ACCEPTEE,
    /** Énergie livrée et payée. */
    EXECUTEE,
    /** Abandonnée : contrat non valide ou solde insuffisant. */
    ANNULEE,
    /** Refusée : la zone n'a plus aucune capacité disponible. */
    REJETEE_RESEAU;

    /** {@return true si aucun changement de statut n'est plus possible} */
    public boolean estFinal() {
        return this == EXECUTEE || this == ANNULEE || this == REJETEE_RESEAU;
    }
}
