package reseau;

/** Nature d'une {@link AlerteReseau}. */
public enum TypeAlerte {
    /** Flux supérieur à la capacité encore disponible de la zone. */
    SURCHARGE,
    /** Équipement hors service. */
    PANNE_EQUIPEMENT,
    /** Membre dont le contrat n'est pas valide au moment d'un échange. */
    CONTRAT_EN_DEFAUT
}
