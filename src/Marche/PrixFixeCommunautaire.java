package Marche;

import java.time.LocalDateTime;
import java.util.List;

/** Prix identique pour tous les échanges. */
public class PrixFixeCommunautaire implements StrategieTarification {

    private final double prixFixe;

    public PrixFixeCommunautaire(double prixFixe) {
        if (prixFixe < 0) throw new IllegalArgumentException("Prix négatif interdit");
        this.prixFixe = prixFixe;
    }

    @Override
    public double calculerPrix(List<Offre> offres, List<Offre> demandes, LocalDateTime instant) {
        return prixFixe;
    }
}
