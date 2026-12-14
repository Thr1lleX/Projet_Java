package Reseau;

/** Conditions météo influençant la production (ensoleillement, vent) et le chauffage (température). */
public class ConditionsEnvironnementales {

    private double ensoleillement; // W/m², >= 0
    private double vitesseVent;    // m/s, >= 0
    private double temperature;    // °C

    public ConditionsEnvironnementales(double ensoleillement, double vitesseVent, double temperature) {
        setEnsoleillement(ensoleillement);
        setVitesseVent(vitesseVent);
        setTemperature(temperature);
    }

    public double getEnsoleillement() { return ensoleillement; }
    public double getVitesseVent() { return vitesseVent; }
    public double getTemperature() { return temperature; }

    public void setEnsoleillement(double ensoleillement) {
        if (ensoleillement < 0) throw new IllegalArgumentException("Ensoleillement négatif interdit");
        this.ensoleillement = ensoleillement;
    }

    public void setVitesseVent(double vitesseVent) {
        if (vitesseVent < 0) throw new IllegalArgumentException("Vitesse du vent négative interdite");
        this.vitesseVent = vitesseVent;
    }

    public void setTemperature(double temperature) {
        this.temperature = temperature; // TODO : borne physique éventuelle (ex. > -90 °C)
    }
}
