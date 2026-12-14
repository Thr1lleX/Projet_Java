package Marche;

import Exceptions.OffreInvalideException;
import Membres.MembreCommunaute;

/**
 * Ordre déposé dans le carnet du marché (vente ou achat).
 * La quantité restante diminue au fil des transactions.
 */
public class Offre {

    private final MembreCommunaute membreEmetteur;
    private final TypeOffre type;
    private double quantite;          // kWh restants
    private final double prixLimite;  // prix min (VENTE) ou max (ACHAT) en €/kWh

    /**
     * @throws OffreInvalideException si l'émetteur/type est nul, la quantité <= 0 ou le prix < 0
     */
    public Offre(MembreCommunaute membreEmetteur, TypeOffre type, double quantite, double prixLimite)
            throws OffreInvalideException {
        if (membreEmetteur == null) throw new OffreInvalideException("Émetteur obligatoire");
        if (type == null) throw new OffreInvalideException("Type d'offre obligatoire");
        if (quantite <= 0) throw new OffreInvalideException("La quantité doit être strictement positive");
        if (prixLimite < 0) throw new OffreInvalideException("Le prix limite ne peut pas être négatif");
        this.membreEmetteur = membreEmetteur;
        this.type = type;
        this.quantite = quantite;
        this.prixLimite = prixLimite;
    }

    public MembreCommunaute getMembreEmetteur() { return membreEmetteur; }
    public TypeOffre getType() { return type; }
    public double getQuantite() { return quantite; }
    public double getPrixLimite() { return prixLimite; }

    /** @return true s'il ne reste plus rien à échanger */
    public boolean estEpuisee() { return quantite <= 0; }

    /**
     * Consomme une partie de l'offre.
     * @throws OffreInvalideException si qte <= 0 ou supérieure à la quantité restante
     */
    public void reduireQuantite(double qte) throws OffreInvalideException {
        if (qte <= 0 || qte > quantite) {
            throw new OffreInvalideException("Quantité à retirer invalide : " + qte);
        }
        quantite -= qte;
    }

    @Override
    public String toString() {
        return type + " " + quantite + " kWh @ " + prixLimite + " €/kWh";
    }
}