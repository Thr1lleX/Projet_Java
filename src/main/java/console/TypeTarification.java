package console;

import marche.EnchereMeilleurPrix;
import marche.PrixFixeCommunautaire;
import marche.StrategieTarification;
import marche.TarificationDynamique;

import java.util.ArrayList;
import java.util.List;

/** Les règles de prix qu'on peut choisir pour le marché. */
enum TypeTarification {
    PRIX_FIXE("Prix fixe communautaire"),
    /** Chacun paie ce qu'il a proposé. */
    ENCHERE("Enchère : chaque acheteur paie son prix limite"),
    /** Le prix change avec l'heure et avec l'équilibre entre offre et demande. */
    DYNAMIQUE("Dynamique, selon l'heure et l'équilibre offre / demande");

    /** Texte du menu. */
    private final String libelle;

    TypeTarification(String libelle) {
        this.libelle = libelle;
    }

    String libelle() {
        return libelle;
    }

    static TypeTarification demander(Saisie saisie) {
        List<String> lignes = new ArrayList<>();
        for (TypeTarification type : values()) {
            lignes.add(type.libelle);
        }
        int indice = Questions.choisirIndice(saisie, "Règle de prix du marché :", lignes);
        return values()[indice];
    }

    /** Crée la stratégie, en demandant le prix si elle en a besoin. */
    StrategieTarification creer(Saisie saisie) {
        if (this == PRIX_FIXE) {
            double prix = saisie.lireNombre("Prix des échanges (€/kWh)", 0, 10, 0.18);
            return new PrixFixeCommunautaire(prix);
        }
        if (this == DYNAMIQUE) {
            double prixBase = saisie.lireNombre("Prix de base (€/kWh)", 0, 10, 0.18);
            return new TarificationDynamique(prixBase);
        }
        return new EnchereMeilleurPrix();
    }
}
