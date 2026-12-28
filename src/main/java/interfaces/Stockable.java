package interfaces;

/** Capacité à stocker de l'énergie. */
public interface Stockable {
    /** @return quantité réellement stockée (kWh), plafonnée par la capacité */
    double stocker(double qte);

    /** @return quantité réellement restituée (kWh), plafonnée par le niveau de stock */
    double destocker(double qte);

    /** @return niveau de stock courant (kWh) */
    double niveauStock();
}