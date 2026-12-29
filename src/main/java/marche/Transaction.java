package marche;

import membres.MembreCommunaute;
import java.time.LocalDateTime;

/** Échange d'énergie entre un vendeur et un acheteur. */
public class Transaction {

    /** Instant simulé de l'échange. */
    private final LocalDateTime horodatage;
    /** Énergie livrée à l'acheteur, en kWh. */
    private final double quantite;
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
        if (horodatage == null || vendeur == null || acheteur == null) {
            throw new IllegalArgumentException("Horodatage, vendeur et acheteur obligatoires");
        }
        if (quantite <= 0 || prix < 0) {
            throw new IllegalArgumentException("Quantité > 0 et prix >= 0 requis");
        }
        if (vendeur.equals(acheteur)) {
            throw new IllegalArgumentException("Vendeur et acheteur doivent être différents");
        }
        this.horodatage = horodatage;
        this.quantite = quantite;
        this.prix = prix;
        this.vendeur = vendeur;
        this.acheteur = acheteur;
        this.statut = StatutTransaction.PROPOSEE;
    }

    /** {@return l'instant simulé de l'échange} */
    public LocalDateTime getHorodatage() { return horodatage; }

    /** {@return l'énergie livrée à l'acheteur, en kWh} */
    public double getQuantite() { return quantite; }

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
