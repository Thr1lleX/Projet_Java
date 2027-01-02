package marche;

import exceptions.OffreInvalideException;
import membres.MembreCommunaute;
import reseau.ZoneReseau;

import java.io.Serializable;

/**
 * Ordre déposé dans le carnet du marché (vente ou achat).
 * La quantité restante diminue au fil des transactions.
 * <p>
 * Pour une vente, la quantité est celle qu'on envoie dans le réseau. Pour un achat, c'est celle
 * qu'on reçoit, donc sans les pertes. Dans les deux cas le prix limite est celui du kWh livré.
 */
public class Offre implements Serializable {

    /** Membre qui a émis l'offre. */
    private final MembreCommunaute membreEmetteur;
    /** Sens de l'offre : vente ou achat. */
    private final TypeOffre type;
    /** Quantité restante, en kWh. */
    private double quantite;
    /** Prix minimal d'une vente ou maximal d'un achat, en €/kWh livré. */
    private final double prixLimite;

    /**
     * Crée une offre.
     *
     * @param membreEmetteur membre qui émet l'offre
     * @param type           vente ou achat
     * @param quantite       quantité en kWh, strictement positive
     * @param prixLimite     prix minimal (vente) ou maximal (achat) en €/kWh livré, positif ou nul
     * @throws OffreInvalideException si un paramètre est absent ou hors limites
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

    /** {@return le membre qui a émis l'offre} */
    public MembreCommunaute getMembreEmetteur() { return membreEmetteur; }

    /** {@return le sens de l'offre} */
    public TypeOffre getType() { return type; }

    /** {@return la quantité restante, en kWh} */
    public double getQuantite() { return quantite; }

    /** {@return le prix limite, en €/kWh livré} */
    public double getPrixLimite() { return prixLimite; }

    /** {@return true s'il ne reste plus rien à échanger, aux arrondis de calcul près} */
    public boolean estEpuisee() { return quantite <= ZoneReseau.TOLERANCE_KWH; }

    /**
     * Consomme une partie de l'offre.
     *
     * @param qte quantité à retirer, en kWh
     * @throws OffreInvalideException si qte est nulle, négative ou supérieure à la quantité restante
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
