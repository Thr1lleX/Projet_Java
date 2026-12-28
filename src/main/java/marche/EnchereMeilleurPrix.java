package marche;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** Enchère : le meilleur enchérisseur (prix d'achat le plus élevé) fixe le prix. */
public class EnchereMeilleurPrix implements StrategieTarification {

    @Override
    public double calculerPrix(List<Offre> offres, List<Offre> demandes, LocalDateTime instant) {
        return demandes.stream()
                .max(Comparator.comparingDouble(Offre::getPrixLimite))
                .orElseThrow(() -> new IllegalArgumentException("Aucune demande d'achat"))
                .getPrixLimite();
    }
}