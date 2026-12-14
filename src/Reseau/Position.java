package Reseau;

/** Position d'un membre ou d'un équipement dans le plan (coordonnées en km). */
public final class Position {

    private final double x;
    private final double y;

    public Position(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public double getX() { return x; }
    public double getY() { return y; }

    /** @return distance euclidienne vers l'autre position */
    public double calculerDistance(Position autre) {
        if (autre == null) throw new IllegalArgumentException("Position obligatoire");
        return Math.hypot(x - autre.x, y - autre.y);
    }
}