package reseau;

import java.io.Serializable;

/** Conditions météo influençant la production (ensoleillement, vent) et le chauffage (température). */
public class ConditionsEnvironnementales implements Serializable {

    /** Ensoleillement, en W/m², positif ou nul. */
    private double ensoleillement;
    /** Vitesse du vent, en m/s, positive ou nulle. */
    private double vitesseVent;
    /** Température extérieure, en °C. */
    private double temperature;

    /**
     * Crée des conditions météo.
     *
     * @param ensoleillement ensoleillement en W/m², positif ou nul
     * @param vitesseVent    vitesse du vent en m/s, positive ou nulle
     * @param temperature    température extérieure, en °C
     * @throws IllegalArgumentException si l'ensoleillement ou le vent est négatif
     */
    public ConditionsEnvironnementales(double ensoleillement, double vitesseVent, double temperature) {
        setEnsoleillement(ensoleillement);
        setVitesseVent(vitesseVent);
        setTemperature(temperature);
    }

    /** {@return l'ensoleillement, en W/m²} */
    public double getEnsoleillement() { return ensoleillement; }

    /** {@return la vitesse du vent, en m/s} */
    public double getVitesseVent() { return vitesseVent; }

    /** {@return la température extérieure, en °C} */
    public double getTemperature() { return temperature; }

    /**
     * Modifie l'ensoleillement.
     *
     * @param ensoleillement ensoleillement en W/m², positif ou nul
     * @throws IllegalArgumentException si la valeur est négative
     */
    public void setEnsoleillement(double ensoleillement) {
        if (ensoleillement < 0) throw new IllegalArgumentException("Ensoleillement négatif interdit");
        this.ensoleillement = ensoleillement;
    }

    /**
     * Modifie la vitesse du vent.
     *
     * @param vitesseVent vitesse en m/s, positive ou nulle
     * @throws IllegalArgumentException si la valeur est négative
     */
    public void setVitesseVent(double vitesseVent) {
        if (vitesseVent < 0) throw new IllegalArgumentException("Vitesse du vent négative interdite");
        this.vitesseVent = vitesseVent;
    }

    /**
     * Modifie la température extérieure.
     *
     * @param temperature température, en °C
     */
    public void setTemperature(double temperature) {
        this.temperature = temperature; // TODO : borne physique éventuelle (ex. > -90 °C)
    }
}
