package interfaces;

import java.time.LocalDateTime;

/** Capacité à produire de l'énergie. */
public interface Producteur {
    /**
     * Produit de l'énergie pendant une heure.
     *
     * @param instant début de l'heure considérée
     * @return énergie produite, en kWh
     */
    double produireEnergie(LocalDateTime instant);

    /** {@return capacité maximale de production (kW)} */
    double capaciteProduction();
}
