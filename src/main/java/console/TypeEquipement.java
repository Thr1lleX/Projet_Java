package console;

import equipements.Batterie;
import equipements.ChauffeEau;
import equipements.Cogeneration;
import equipements.Eolienne;
import equipements.Equipement;
import equipements.Hydrolienne;
import equipements.LaveLinge;
import equipements.PanneauSolaire;
import equipements.PompeAChaleur;
import equipements.VehiculeElectriqueV2G;
import reseau.ZoneReseau;

import java.util.ArrayList;
import java.util.List;

/** Les équipements qu'on peut ajouter. Les valeurs par défaut donnent un ordre de grandeur. */
enum TypeEquipement {
    PANNEAU_SOLAIRE("Panneau solaire"),
    EOLIENNE("Éolienne"),
    /** Turbine qui utilise les marées. */
    HYDROLIENNE("Hydrolienne"),
    COGENERATION("Cogénération"),
    BATTERIE("Batterie"),
    /** Voiture électrique qui peut aussi rendre son énergie au réseau. */
    VEHICULE_V2G("Véhicule électrique V2G"),
    CHAUFFE_EAU("Chauffe-eau"),
    LAVE_LINGE("Lave-linge"),
    POMPE_A_CHALEUR("Pompe à chaleur");

    /** Texte du menu, qui sert aussi de nom par défaut. */
    private final String libelle;

    TypeEquipement(String libelle) {
        this.libelle = libelle;
    }

    String libelle() {
        return libelle;
    }

    static TypeEquipement demander(Saisie saisie) {
        List<String> lignes = new ArrayList<>();
        for (TypeEquipement type : values()) {
            lignes.add(type.libelle);
        }
        int indice = Questions.choisirIndice(saisie, "Équipement :", lignes);
        return values()[indice];
    }

    /** Demande les caractéristiques de l'équipement et le crée. */
    Equipement creer(String nom, ZoneReseau zone, Saisie saisie) {
        switch (this) {
            case PANNEAU_SOLAIRE:
                return creerPanneauSolaire(nom, zone, saisie);
            case EOLIENNE:
                return creerEolienne(nom, zone, saisie);
            case HYDROLIENNE:
                return creerHydrolienne(nom, zone, saisie);
            case COGENERATION:
                return creerCogeneration(nom, zone, saisie);
            case BATTERIE:
                return creerBatterie(nom, zone, saisie);
            case VEHICULE_V2G:
                return creerVoiture(nom, zone, saisie);
            case CHAUFFE_EAU:
                return creerChauffeEau(nom, zone, saisie);
            case LAVE_LINGE:
                return creerLaveLinge(nom, zone, saisie);
            case POMPE_A_CHALEUR:
                return creerPompeAChaleur(nom, zone, saisie);
            default:
                throw new IllegalStateException("Équipement non prévu : " + this);
        }
    }

    private static Equipement creerPanneauSolaire(String nom, ZoneReseau zone, Saisie saisie) {
        double puissance = saisie.lireNombre("Puissance crête (kW)", 0.01, 1e5, 6);
        double surface = saisie.lireNombre("Surface (m²)", 0.1, 1e5, 30);
        double rendement = saisie.lireNombre("Rendement (0 à 1)", 0.01, 1, 0.2);
        return new PanneauSolaire(nom, zone, puissance, surface, rendement);
    }

    private static Equipement creerEolienne(String nom, ZoneReseau zone, Saisie saisie) {
        double puissance = saisie.lireNombre("Puissance nominale (kW)", 0.01, 1e5, 5);
        double ventDemarrage = saisie.lireNombre("Vent de démarrage (m/s)", 0, 100, 3);
        double ventNominal = saisie.lireNombre("Vent de puissance nominale (m/s)", 0, 100, 12);
        double ventCoupure = saisie.lireNombre("Vent de coupure (m/s)", 0, 100, 25);
        return new Eolienne(nom, zone, puissance, ventDemarrage, ventNominal, ventCoupure);
    }

    private static Equipement creerHydrolienne(String nom, ZoneReseau zone, Saisie saisie) {
        double puissance = saisie.lireNombre("Puissance nominale (kW)", 0.01, 1e5, 5);
        return new Hydrolienne(nom, zone, puissance);
    }

    private static Equipement creerCogeneration(String nom, ZoneReseau zone, Saisie saisie) {
        double puissance = saisie.lireNombre("Puissance électrique (kW)", 0.01, 1e5, 5);
        return new Cogeneration(nom, zone, puissance);
    }

    /** Pas private, car on s'en sert aussi pour la batterie communautaire. */
    static Batterie creerBatterie(String nom, ZoneReseau zone, Saisie saisie) {
        double capacite = saisie.lireNombre("Capacité (kWh)", 0.1, 1e6, 10);
        double degradation = saisie.lireNombre("Capacité perdue par cycle (%)", 0, 100, 0.01) / 100;
        double puissance = saisie.lireNombre("Puissance de charge et de décharge (kW)", 0.01, 1e5, 3);
        double rendement = saisie.lireNombre("Rendement (0 à 1)", 0.01, 1, 0.95);
        return new Batterie(nom, zone, capacite, degradation, puissance, rendement);
    }

    private static Equipement creerVoiture(String nom, ZoneReseau zone, Saisie saisie) {
        double capacite = saisie.lireNombre("Capacité (kWh)", 1, 1000, 40);
        double degradation = saisie.lireNombre("Capacité perdue par cycle (%)", 0, 100, 0.01) / 100;
        double puissance = saisie.lireNombre("Puissance de charge (kW)", 0.01, 1e5, 7);
        double rendement = saisie.lireNombre("Rendement (0 à 1)", 0.01, 1, 0.9);
        double reserve = saisie.lireNombre("Réserve pour le trajet (kWh)", 0, capacite, 0.4 * capacite);
        VehiculeElectriqueV2G voiture =
                new VehiculeElectriqueV2G(nom, zone, capacite, degradation, puissance, rendement, reserve);

        // La voiture est vide au départ et stocker() ne charge que pendant une heure,
        // il faut donc l'appeler plusieurs fois.
        double niveau = saisie.lireNombre("Charge actuelle (kWh)", 0, capacite, 0.6 * capacite);
        while (niveau - voiture.getEtatCharge() > ZoneReseau.TOLERANCE_KWH) {
            double manque = niveau - voiture.getEtatCharge();
            voiture.stocker(manque / voiture.getRendement());
        }
        return voiture;
    }

    private static Equipement creerChauffeEau(String nom, ZoneReseau zone, Saisie saisie) {
        double puissance = saisie.lireNombre("Puissance (kW)", 0.01, 1e5, 3);
        double volume = saisie.lireNombre("Volume du ballon (L)", 1, 1e5, 200);
        double consigne = saisie.lireNombre("Température de consigne (°C)", 20, 95, 55);
        double eauFroide = saisie.lireNombre("Température de l'eau froide (°C)", 0, 30, 15);
        double soutirage = saisie.lireNombre("Eau chaude utilisée par heure (L)", 0, volume, 0.04 * volume);
        double pertes = saisie.lireNombre("Pertes thermiques par heure (0 à 1)", 0, 1, 0.01);
        double piece = saisie.lireNombre("Température de la pièce (°C)", -20, 50, 20);
        return new ChauffeEau(nom, zone, puissance, volume, consigne, eauFroide, soutirage, pertes, piece);
    }

    private static Equipement creerLaveLinge(String nom, ZoneReseau zone, Saisie saisie) {
        double puissance = saisie.lireNombre("Puissance (kW)", 0.01, 1e5, 2);
        double duree = saisie.lireNombre("Durée d'un cycle (h)", 0.1, 24, 1.5);
        return new LaveLinge(nom, zone, puissance, duree);
    }

    private static Equipement creerPompeAChaleur(String nom, ZoneReseau zone, Saisie saisie) {
        double puissance = saisie.lireNombre("Puissance électrique maximale (kW)", 0.01, 1e5, 3);
        double cop = saisie.lireNombre("COP à la température de référence", 1, 10, 3.5);
        double variationCop = saisie.lireNombre("Variation du COP par degré", 0, 1, 0.1);
        double consigne = saisie.lireNombre("Température de consigne (°C)", 5, 30, 20);
        double reference = saisie.lireNombre("Température de référence du COP (°C)", -30, 30, 7);
        double deperditions = saisie.lireNombre("Déperditions du logement (kW/°C)", 0, 100, 0.15);
        return new PompeAChaleur(nom, zone, puissance, cop, variationCop, consigne, reference, deperditions);
    }
}
