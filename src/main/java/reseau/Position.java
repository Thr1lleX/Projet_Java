package reseau;

import java.io.Serializable;

/** Position d'un membre ou d'un équipement dans le plan (coordonnées en km). */
public final class Position implements Serializable {

    /** Abscisse, en km. */
    private final double x;
    /** Ordonnée, en km. */
    private final double y;

    /**
     * Crée une position.
     *
     * @param x abscisse, en km
     * @param y ordonnée, en km
     */
    public Position(double x, double y) {
        this.x = x;
        this.y = y;
    }

    /** {@return l'abscisse, en km} */
    public double getX() { return x; }

    /** {@return l'ordonnée, en km} */
    public double getY() { return y; }

    /**
     * Calcule la distance euclidienne vers une autre position.
     *
     * @param autre autre position
     * @return distance, en km
     * @throws IllegalArgumentException si l'autre position est nulle
     */
    public double calculerDistance(Position autre) {
        if (autre == null) throw new IllegalArgumentException("Position obligatoire");
        return Math.hypot(x - autre.x, y - autre.y);
    }
}