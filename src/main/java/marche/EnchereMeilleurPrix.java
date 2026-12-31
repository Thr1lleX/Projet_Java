package marche;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Chaque acheteur paie le prix qu'il a lui-même proposé. Comme le marché sert d'abord ceux qui
 * proposent le plus, il n'y a pas de tri à refaire ici.
 */
public class EnchereMeilleurPrix implements StrategieTarification {

    /** {@return prix limite de la demande servie (€/kWh)} */
    @Override
    public double calculerPrix(List<Offre> offres, List<Offre> demandes, Offre achat, LocalDateTime instant) {
        return achat.getPrixLimite();
    }
}
