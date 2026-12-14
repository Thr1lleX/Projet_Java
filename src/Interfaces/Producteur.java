package Interfaces;

import java.time.LocalDateTime;

/** Capacité à produire de l'énergie. */
public interface Producteur {
    /** @return énergie produite (kWh) à l'instant donné */
    double produireEnergie(LocalDateTime instant);

    /** @return capacité maximale de production (kW) */
    double capaciteProduction();
}
