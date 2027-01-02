package reseau;

import java.time.LocalDateTime;

/**
 * Profil météo d'une journée type, répété chaque jour.
 * <ul>
 *   <li><b>Soleil</b> : sinusoïde de 6 h à 18 h, maximale à midi, nulle la nuit.</li>
 *   <li><b>Température</b> : oscille autour de la moyenne, maximale à 15 h et minimale
 *       à 3 h.</li>
 *   <li><b>Vent</b> : constant.</li>
 * </ul>
 * Seule l'heure compte : les minutes et la saison sont ignorées.
 */
public class MeteoJournaliere implements ProfilMeteo {

    /** Ensoleillement à midi, en W/m². */
    private final double ensoleillementMax;
    /** Vitesse du vent, en m/s. */
    private final double vent;
    /** Température moyenne de la journée, en °C. */
    private final double temperatureMoyenne;
    /** Écart entre la moyenne et le maximum, en °C. */
    private final double amplitude;

    /**
     * Crée un profil journalier.
     *
     * @param ensoleillementMax  ensoleillement à midi, en W/m², positif ou nul
     * @param vent               vitesse du vent, en m/s, positive ou nulle
     * @param temperatureMoyenne température moyenne de la journée, en °C
     * @param amplitude          écart entre la moyenne et le maximum, en °C, positif ou nul
     * @throws IllegalArgumentException si un paramètre est hors limites ou non fini
     */
    public MeteoJournaliere(
            double ensoleillementMax,
            double vent,
            double temperatureMoyenne,
            double amplitude) {

        if (!Double.isFinite(ensoleillementMax) || ensoleillementMax < 0) {
            throw new IllegalArgumentException("Ensoleillement max invalide");
        }
        if (!Double.isFinite(vent) || vent < 0) {
            throw new IllegalArgumentException("Vent invalide");
        }
        if (!Double.isFinite(temperatureMoyenne)) {
            throw new IllegalArgumentException("Température moyenne invalide");
        }
        if (!Double.isFinite(amplitude) || amplitude < 0) {
            throw new IllegalArgumentException("Amplitude invalide");
        }
        this.ensoleillementMax = ensoleillementMax;
        this.vent = vent;
        this.temperatureMoyenne = temperatureMoyenne;
        this.amplitude = amplitude;
    }

    @Override
    public void appliquer(LocalDateTime instant, ConditionsEnvironnementales conditions) {
        if (instant == null || conditions == null) {
            throw new IllegalArgumentException("Instant et conditions obligatoires");
        }

        int h = instant.getHour();
        double soleil = Math.max(0.0, ensoleillementMax * Math.sin(Math.PI * (h - 6) / 12.0));
        double temperature = temperatureMoyenne + amplitude * Math.cos(2.0 * Math.PI * (h - 15) / 24.0);

        conditions.setEnsoleillement(soleil);
        conditions.setVitesseVent(vent);
        conditions.setTemperature(temperature);
}
}
