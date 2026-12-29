package interfaces;

/** Capacité à stocker de l'énergie. */
public interface Stockable {
    /**
     * Prend de l'énergie au réseau, dans la limite de ce que le stockage peut accepter.
     *
     * @param qte énergie proposée par le réseau, en kWh, positive ou nulle
     * @return énergie réellement prise au réseau, en kWh
     */
    double stocker(double qte);

    /**
     * Rend de l'énergie au réseau, dans la limite de ce que le stockage peut livrer.
     *
     * @param qte énergie demandée par le réseau, en kWh, positive ou nulle
     * @return énergie réellement livrée au réseau, en kWh
     */
    double destocker(double qte);

    /** {@return niveau de stock courant (kWh)} */
    double niveauStock();
}