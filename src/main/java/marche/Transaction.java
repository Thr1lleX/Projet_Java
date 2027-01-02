package marche;

import membres.MembreCommunaute;
import java.io.Serializable;
import java.time.LocalDateTime;

/** Échange d'énergie entre un vendeur et un acheteur. */
public class Transaction implements Serializable {

    /** Instant simulé de l'échange. */
    private final LocalDateTime horodatage;
    /** Énergie livrée à l'acheteur, en kWh. */
    private final double quantite;
    /** Énergie injectée par le vendeur, pertes réseau comprises, en kWh. */
    private final double quantiteInjectee;
    /** Prix unitaire, en €/kWh. */
    private final double prix;
    /** Membre qui vend. */
    private final MembreCommunaute vendeur;
    /** Membre qui achète. */
    private final MembreCommunaute acheteur;
    /** Étape courante du cycle de vie. */
    private StatutTransaction statut;

    /**
     * Crée une transaction au statut {@code PROPOSEE}.
     *
     * @param horodatage instant simulé de l'échange
     * @param quantite   énergie livrée en kWh, strictement positive
     * @param prix       prix unitaire en €/kWh, positif ou nul
     * @param vendeur    membre qui vend
     * @param acheteur   membre qui achète, différent du vendeur
     * @throws IllegalArgumentException si un paramètre est absent ou hors limites
     */
    public Transaction(LocalDateTime horodatage, double quantite, double prix,
                       MembreCommunaute vendeur, MembreCommunaute acheteur) {
        this(horodatage, quantite, quantite, prix, vendeur, acheteur);
    }

    /**
     * Crée une transaction en distinguant l'énergie livrée de l'énergie injectée.
     *
     * @param horodatage instant simulé de l'échange
     * @param quantite énergie livrée en kWh, strictement positive
     * @param quantiteInjectee énergie injectée en kWh, au moins égale à la quantité livrée
     * @param prix prix unitaire en €/kWh livré, positif ou nul
     * @param vendeur membre qui vend
     * @param acheteur membre qui achète, différent du vendeur
     * @throws IllegalArgumentException si un paramètre est absent ou hors limites
     */
    public Transaction(LocalDateTime horodatage, double quantite, double quantiteInjectee,
                       double prix, MembreCommunaute vendeur, MembreCommunaute acheteur) {
        if (horodatage == null || vendeur == null || acheteur == null) {
            throw new IllegalArgumentException("Horodatage, vendeur et acheteur obligatoires");
        }
        if (quantite <= 0 || quantiteInjectee < quantite || prix < 0
                || !Double.isFinite(quantite) || !Double.isFinite(quantiteInjectee)
                || !Double.isFinite(prix)) {
            throw new IllegalArgumentException("Quantités finies, injectée >= livrée > 0 et prix >= 0 requis");
        }
        if (vendeur.equals(acheteur)) {
            throw new IllegalArgumentException("Vendeur et acheteur doivent être différents");
        }
        this.horodatage = horodatage;
        this.quantite = quantite;
        this.quantiteInjectee = quantiteInjectee;
        this.prix = prix;
        this.vendeur = vendeur;
        this.acheteur = acheteur;
        this.statut = StatutTransaction.PROPOSEE;
    }

    /** {@return l'instant simulé de l'échange} */
    public LocalDateTime getHorodatage() { return horodatage; }

    /** {@return l'énergie livrée à l'acheteur, en kWh} */
    public double getQuantite() { return quantite; }

    /** {@return l'énergie injectée par le vendeur, pertes réseau comprises, en kWh} */
    public double getQuantiteInjectee() { return quantiteInjectee; }

    /** {@return le prix unitaire, en €/kWh} */
    public double getPrix() { return prix; }

    /** {@return le membre qui vend} */
    public MembreCommunaute getVendeur() { return vendeur; }

    /** {@return le membre qui achète} */
    public MembreCommunaute getAcheteur() { return acheteur; }

    /** {@return le statut courant} */
    public StatutTransaction getStatut() { return statut; }

    /** {@return montant total (quantité x prix unitaire)} */
    public double getMontant() { return quantite * prix; }

    /**
     * Change le statut en respectant les transitions autorisées :
     * PROPOSEE vers ACCEPTEE, ANNULEE ou REJETEE_RESEAU ; ACCEPTEE vers EXECUTEE ou ANNULEE.
     *
     * @param nouveau nouveau statut
     * @throws IllegalStateException si la transition est interdite
     */
    public void setStatut(StatutTransaction nouveau) {
        boolean ok = switch (statut) {
            case PROPOSEE -> nouveau == StatutTransaction.ACCEPTEE
                    || nouveau == StatutTransaction.ANNULEE
                    || nouveau == StatutTransaction.REJETEE_RESEAU;
            case ACCEPTEE -> nouveau == StatutTransaction.EXECUTEE
                    || nouveau == StatutTransaction.ANNULEE;
            default -> false;
        };
        if (!ok) throw new IllegalStateException("Transition interdite : " + statut + " -> " + nouveau);
        this.statut = nouveau;
    }
}
