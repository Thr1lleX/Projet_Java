package simulation;

import java.time.LocalDateTime;

/**
 * Ce qu'on attend pour une heure à venir. Les énergies sont en kWh.
 *
 * @param instant      début de l'heure
 * @param production   production attendue
 * @param consommation consommation attendue
 */
public record PrevisionHoraire(LocalDateTime instant, double production, double consommation) {

    /** {@return ce qu'il restera (positif) ou ce qui manquera (négatif), avant les batteries et le marché} */
    public double solde() {
        return production - consommation;
    }
}
