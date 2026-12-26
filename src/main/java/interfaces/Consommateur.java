package interfaces;

import java.time.LocalDateTime;

/** Capacité à consommer de l'énergie. */
public interface Consommateur {
    /** @return énergie consommée (kWh) à l'instant donné */
    double consommerEnergie(LocalDateTime instant);

    /** @return besoin d'énergie courant (kWh) */
    double besoinEnergie();
}