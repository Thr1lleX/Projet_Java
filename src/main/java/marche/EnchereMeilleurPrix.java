package marche;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Enchère au meilleur prix : chaque acheteur paie le prix qu'il a proposé.
 * Le marché sert les acheteurs du plus offrant au moins offrant, donc l'énergie
 * disponible va d'abord aux meilleures enchères.
 */
public class EnchereMeilleurPrix implements StrategieTarification {

    /** {@return prix limite de la demande servie (€/kWh)} */
    @Override
    public double calculerPrix(List<Offre> offres, List<Offre> demandes, Offre achat, LocalDateTime instant) {
        return achat.getPrixLimite();
    }
}
