package marche;

import java.time.LocalDateTime;
import java.util.List;

/** Patron Stratégie : calcule le prix unitaire (€/kWh) d'un échange. */
public interface StrategieTarification {

    /**
     * @param offres   offres de vente du carnet (non vide)
     * @param demandes demandes d'achat du carnet (non vide)
     * @param instant  instant de la simulation
     * @return prix unitaire en €/kWh
     */
    double calculerPrix(List<Offre> offres, List<Offre> demandes, LocalDateTime instant);
}