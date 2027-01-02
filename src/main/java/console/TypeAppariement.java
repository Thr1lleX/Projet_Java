package console;

import marche.AppariementParEquite;
import marche.AppariementParPertes;
import marche.AppariementParPrix;
import marche.StrategieAppariement;

import java.util.ArrayList;
import java.util.List;

/** Les règles qu'on peut choisir pour décider qui échange avec qui. */
enum TypeAppariement {
    PRIX("Meilleur prix : l'acheteur qui paie le plus d'abord"),
    PERTES("Moins de pertes : les membres les plus proches d'abord"),
    EQUITE("Équité : les membres qui ont le moins échangé d'abord");

    /** Texte du menu. */
    private final String libelle;

    TypeAppariement(String libelle) {
        this.libelle = libelle;
    }

    String libelle() {
        return libelle;
    }

    static TypeAppariement demander(Saisie saisie) {
        List<String> lignes = new ArrayList<>();
        for (TypeAppariement type : values()) {
            lignes.add(type.libelle);
        }
        int indice = Questions.choisirIndice(saisie, "Qui servir en premier :", lignes);
        return values()[indice];
    }

    StrategieAppariement creer() {
        return switch (this) {
            case PRIX -> new AppariementParPrix();
            case PERTES -> new AppariementParPertes();
            case EQUITE -> new AppariementParEquite();
        };
    }
}
