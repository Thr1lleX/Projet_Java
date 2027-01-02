package equipements;

import reseau.ConditionsEnvironnementales;
import reseau.ZoneReseau;

import java.io.Serializable;
import java.util.UUID;

/** Racine de la hiérarchie : identité, nom et zone réseau de rattachement. */
public abstract class Equipement implements Serializable {

    /** Identifiant unique, généré à la création. */
    private final UUID id;
    /** Nom affiché, non vide. */
    private String nom;
    /** Zone réseau de rattachement. */
    private final ZoneReseau zone;
    /** Vrai tant que l'équipement est en panne. */
    private boolean enPanne;

    /**
     * Crée un équipement rattaché à une zone.
     *
     * @param nom  nom de l'équipement, non vide
     * @param zone zone réseau de rattachement
     * @throws IllegalArgumentException si le nom est vide ou si la zone est nulle
     */
    protected Equipement(String nom, ZoneReseau zone) {
        if (zone == null) throw new IllegalArgumentException("Zone réseau obligatoire");
        this.id = UUID.randomUUID();
        this.zone = zone;
        setNom(nom);
    }

    /** {@return l'identifiant de l'équipement} */
    public UUID getId() { return id; }

    /** {@return {@code true} si l'équipement est en panne} */
    public boolean estEnPanne() { return enPanne; }

    /**
     * Met l'équipement en panne ou le répare. Un équipement en panne reste chez son membre, mais la
     * simulation l'ignore : il ne produit, ne consomme et ne stocke plus rien.
     *
     * @param enPanne {@code true} pour une panne, {@code false} pour une réparation
     */
    public void setEnPanne(boolean enPanne) { this.enPanne = enPanne; }

    /** {@return le nom de l'équipement} */
    public String getNom() { return nom; }

    /** {@return la zone réseau de rattachement} */
    public ZoneReseau getZone() { return zone; }

    /**
     * Renomme l'équipement.
     *
     * @param nom nouveau nom, non vide
     * @throws IllegalArgumentException si le nom est nul ou vide
     */
    public void setNom(String nom) {
        if (nom == null || nom.isBlank()) throw new IllegalArgumentException("Nom obligatoire");
        this.nom = nom;
    }

    /**
     * Interroge la zone pour connaître la météo, dont dépendent la production et la
     * consommation.
     *
     * @return les conditions environnementales courantes de la zone
     */
    protected ConditionsEnvironnementales getFacteursEnvironnementaux() {
        return zone.getFacteursEnvironnementaux();
    }
}
