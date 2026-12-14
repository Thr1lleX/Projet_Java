package Equipements;

import Interfaces.Producteur;
import Reseau.ZoneReseau;

/** Équipement producteur d'énergie. {@code produireEnergie} est laissée aux sous-classes. */
public abstract class SourceProduction extends Equipement implements Producteur {

    private final double puissanceNominale; // kW

    protected SourceProduction(String nom, ZoneReseau zone, double puissanceNominale) {
        super(nom, zone);
        if (puissanceNominale <= 0) throw new IllegalArgumentException("Puissance nominale > 0 requise");
        this.puissanceNominale = puissanceNominale;
    }

    public double getPuissanceNominale() { return puissanceNominale; }

    @Override
    public double capaciteProduction() { return puissanceNominale; }
}
