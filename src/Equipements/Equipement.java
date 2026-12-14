package Equipements;

import Reseau.ConditionsEnvironnementales;
import Reseau.ZoneReseau;

import java.util.UUID;

/** Racine de la hiérarchie : identité, nom et zone réseau de rattachement. */
public abstract class Equipement {

    private final UUID id;
    private String nom;
    private final ZoneReseau zone;

    protected Equipement(String nom, ZoneReseau zone) {
        if (zone == null) throw new IllegalArgumentException("Zone réseau obligatoire");
        this.id = UUID.randomUUID();
        this.zone = zone;
        setNom(nom);
    }

    public UUID getId() { return id; }
    public String getNom() { return nom; }
    public ZoneReseau getZone() { return zone; }

    public void setNom(String nom) {
        if (nom == null || nom.isBlank()) throw new IllegalArgumentException("Nom obligatoire");
        this.nom = nom;
    }

    /** Interroge la zone pour les facteurs environnementaux (utilisé par produire/consommer). */
    protected ConditionsEnvironnementales getFacteursEnvironnementaux() {
        return zone.getFacteursEnvironnementaux();
    }
}
