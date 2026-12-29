package marche;

import java.time.LocalDateTime;
import java.util.List;

/** Prix = base x facteur horaire x facteur d'équilibre offre/demande. */
public class TarificationDynamique implements StrategieTarification {

    /** Prix avant application des facteurs, en €/kWh. */
    private final double prixBase;

    /**
     * Crée une tarification dynamique.
     *
     * @param prixBase prix de base en €/kWh, positif ou nul
     * @throws IllegalArgumentException si le prix est négatif
     */
    public TarificationDynamique(double prixBase) {
        if (prixBase < 0) throw new IllegalArgumentException("Prix de base négatif interdit");
        this.prixBase = prixBase;
    }

    @Override
    public double calculerPrix(List<Offre> offres, List<Offre> demandes, Offre achat, LocalDateTime instant) {
        return prixBase * facteurHoraire(instant.getHour()) * facteurEquilibre(offres, demandes);
    }

    /** Facteur horaire : 1,3 de 18 h à 21 h, 0,8 de minuit à 6 h, 1 sinon. */
    private double facteurHoraire(int heure) {
        if (heure >= 18 && heure < 21) return 1.3;  // pointe du soir
        if (heure < 6) return 0.8;                  // nuit
        return 1.0;
    }

    /** Rapport entre la demande et l'offre totales, borné entre 0,5 et 2. */
    private double facteurEquilibre(List<Offre> offres, List<Offre> demandes) {
        double offre = offres.stream().mapToDouble(Offre::getQuantite).sum();
        double demande = demandes.stream().mapToDouble(Offre::getQuantite).sum();
        if (offre <= 0) return 2.0;
        return Math.max(0.5, Math.min(2.0, demande / offre)); // borné [0.5 ; 2]
    }
}
