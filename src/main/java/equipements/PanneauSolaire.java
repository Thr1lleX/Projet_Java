package equipements;

import reseau.ZoneReseau;

import java.time.LocalDateTime;

public class PanneauSolaire extends SourceProduction {

    private final double surface;   // m²
    private final double rendement; // dans ]0 ; 1]

    public PanneauSolaire(String nom, ZoneReseau zone, double puissanceNominale,
                          double surface, double rendement) {
        super(nom, zone, puissanceNominale);
        if (surface <= 0) throw new IllegalArgumentException("Surface > 0 requise");
        if (rendement <= 0 || rendement > 1) throw new IllegalArgumentException("Rendement dans ]0 ; 1]");
        this.surface = surface;
        this.rendement = rendement;
    }

    public double getSurface() { return surface; }
    public double getRendement() { return rendement; }

    @Override
    public double produireEnergie(LocalDateTime instant) {
        // TODO : surface x rendement x getFacteursEnvironnementaux().getEnsoleillement(), plafonné à la capacité
        throw new UnsupportedOperationException("TODO");
    }
}
