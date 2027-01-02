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
    private boolean enPanne;
    public boolean estEnPanne() { return enPanne; }
    public void setEnPanne(boolean enPanne) { this.enPanne = enPanne; }
    public UUID getId() { return id; }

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
