package membres;

import contrats.Contrat;
import reseau.Position;

/** Particulier : seuil de découvert faible. */
public class ProsommateurResidentiel extends MembreCommunaute {

    /** Plancher du solde d'un particulier, en euros. */
    public static final double SEUIL_DECOUVERT = -50.0;

    /** Nombre d'occupants du logement, au moins 1. */
    private int nbOccupants;

    /**
     * Crée un particulier.
     *
     * @param position     emplacement dans le réseau
     * @param contrat      contrat d'énergie
     * @param soldeInitial solde de départ, en euros
     * @param nbOccupants  nombre d'occupants, au moins 1
     * @throws IllegalArgumentException si un paramètre est absent ou hors limites
     */
    public ProsommateurResidentiel(Position position, Contrat contrat, double soldeInitial,
                                   int nbOccupants) {
        super(position, contrat, soldeInitial, SEUIL_DECOUVERT);
        setNbOccupants(nbOccupants);
    }

    /** {@return le nombre d'occupants du logement} */
    public int getNbOccupants() { return nbOccupants; }

    /**
     * Modifie le nombre d'occupants.
     *
     * @param nbOccupants nombre d'occupants, au moins 1
     * @throws IllegalArgumentException si le nombre est nul ou négatif
     */
    public void setNbOccupants(int nbOccupants) {
        if (nbOccupants <= 0) throw new IllegalArgumentException("Au moins 1 occupant");
        this.nbOccupants = nbOccupants;
    }
}