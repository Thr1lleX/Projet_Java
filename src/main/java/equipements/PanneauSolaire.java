package equipements;

import reseau.ZoneReseau;

import java.time.LocalDateTime;

/**
 * Panneau solaire photovoltaïque : sa production dépend de l'ensoleillement fourni
 * par la zone réseau, de sa surface et de son rendement :
 * <pre>
 *   P (kW) = ensoleillement (W/m²) × surface (m²) × rendement / 1000
 * </pre>
 * La division par 1000 convertit les W en kW. Le résultat est plafonné à la
 * puissance nominale par {@link SourceProduction#produireEnergie}. La nuit,
 * l'ensoleillement est nul, donc la production aussi.
 */
public class PanneauSolaire extends SourceProduction {

    /** Surface de captage des panneaux, en m². */
    private final double surface;

    /** Rendement de conversion du rayonnement en électricité, dans ]0 ; 1]. */
    private final double rendement;

    /**
     * Crée un panneau solaire.
     *
     * @param nom               nom de l'équipement (non vide)
     * @param zone              zone réseau de rattachement, qui fournit l'ensoleillement (non nulle)
     * @param puissanceNominale puissance crête en kW, plafond de la production, strictement positive
     * @param surface           surface de captage en m², strictement positive
     * @param rendement         rendement de conversion, dans ]0 ; 1]
     * @throws IllegalArgumentException si la surface ou le rendement sont hors limites,
     *                                  ou si un autre paramètre est invalide
     */
    public PanneauSolaire(String nom, ZoneReseau zone, double puissanceNominale,
            double surface, double rendement) {
        super(nom, zone, puissanceNominale);
        if (surface <= 0)
            throw new IllegalArgumentException("Surface > 0 requise");
        if (rendement <= 0 || rendement > 1)
            throw new IllegalArgumentException("Rendement dans ]0 ; 1]");
        this.surface = surface;
        this.rendement = rendement;
    }

    /**
     * Renvoie la surface de captage, en m².
     *
     * @return la surface de captage, en m²
     */
    public double getSurface() {
        return surface;
    }

    /**
     * Renvoie le rendement de conversion, dans ]0 ; 1].
     *
     * @return le rendement de conversion, dans ]0 ; 1]
     */
    public double getRendement() {
        return rendement;
    }

    /**
     * {@inheritDoc}
     * <p>
     * Applique la formule décrite dans la Javadoc de la classe, à partir de
     * l'ensoleillement courant de la zone réseau.
     */
    @Override
    protected double puissanceKw(LocalDateTime instant) {

        double ensoleillement = getFacteursEnvironnementaux().getEnsoleillement();

        return ensoleillement * surface * rendement / 1000.0;
    }
}
