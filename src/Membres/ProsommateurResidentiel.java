package Membres;

import Contrats.Contrat;
import Reseau.Position;

/** Particulier : seuil de découvert faible. */
public class ProsommateurResidentiel extends MembreCommunaute {

    public static final double SEUIL_DECOUVERT = -50.0;

    private int nbOccupants;

    public ProsommateurResidentiel(Position position, Contrat contrat, double soldeInitial,
                                   int nbOccupants) {
        super(position, contrat, soldeInitial, SEUIL_DECOUVERT);
        setNbOccupants(nbOccupants);
    }

    public int getNbOccupants() { return nbOccupants; }

    public void setNbOccupants(int nbOccupants) {
        if (nbOccupants <= 0) throw new IllegalArgumentException("Au moins 1 occupant");
        this.nbOccupants = nbOccupants;
    }
}