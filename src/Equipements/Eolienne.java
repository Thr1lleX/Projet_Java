package Equipements;

import Reseau.ZoneReseau;

import java.time.LocalDateTime;

public class Eolienne extends SourceProduction {

    private final double ventMin;     // m/s : seuil de démarrage
    private final double ventNominal; // m/s : puissance nominale atteinte
    private final double ventMax;     // m/s : arrêt de sécurité

    public Eolienne(String nom, ZoneReseau zone, double puissanceNominale,
                    double ventMin, double ventNominal, double ventMax) {
        super(nom, zone, puissanceNominale);
        if (!(0 <= ventMin && ventMin < ventNominal && ventNominal < ventMax)) {
            throw new IllegalArgumentException("Il faut 0 <= ventMin < ventNominal < ventMax");
        }
        this.ventMin = ventMin;
        this.ventNominal = ventNominal;
        this.ventMax = ventMax;
    }

    public double getVentMin() { return ventMin; }
    public double getVentNominal() { return ventNominal; }
    public double getVentMax() { return ventMax; }

    @Override
    public double produireEnergie(LocalDateTime instant) {
        // TODO : 0 si vent < ventMin ou > ventMax ; montée jusqu'à ventNominal ; puis puissance nominale
        throw new UnsupportedOperationException("TODO");
    }
}