package marche;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/** Patron Stratégie : calcule le prix unitaire (€/kWh) d'un échange. */
public interface StrategieTarification extends Serializable {

    /**
     * Calcule le prix unitaire d'un échange.
     *
     * @param offres   offres de vente du carnet (non vide)
     * @param demandes demandes d'achat du carnet (non vide)
     * @param achat    la demande qu'on est en train de servir (elle est aussi dans {@code demandes})
     * @param instant  instant de la simulation
     * @return prix unitaire en €/kWh
     */
    double calculerPrix(List<Offre> offres, List<Offre> demandes, Offre achat, LocalDateTime instant);
}
