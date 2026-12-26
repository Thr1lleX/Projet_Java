package equipements;

import interfaces.Consommateur;
import reseau.ZoneReseau;

/** Équipement consommateur d'énergie. {@code consommerEnergie} est laissée aux sous-classes. */
public abstract class SourceConsommation extends Equipement implements Consommateur {

    private final double puissanceConsommee; // kW

    protected SourceConsommation(String nom, ZoneReseau zone, double puissanceConsommee) {
        super(nom, zone);
        if (puissanceConsommee <= 0) throw new IllegalArgumentException("Puissance > 0 requise");
        this.puissanceConsommee = puissanceConsommee;
    }

    public double getPuissanceConsommee() { return puissanceConsommee; }

    @Override
    public double besoinEnergie() {
        // TODO : besoin sur le pas de temps courant (puissanceConsommee x durée du pas)
        throw new UnsupportedOperationException("TODO");
    }
}
