package reseau;

/** Nature d'une {@link AlerteReseau}. */
public enum TypeAlerte {
    /** Trop d'énergie pour la place qui reste dans la zone. */
    SURCHARGE,
    /** Équipement en panne. */
    PANNE_EQUIPEMENT,
    /** Un membre a voulu échanger sans contrat valide. */
    CONTRAT_EN_DEFAUT
}
