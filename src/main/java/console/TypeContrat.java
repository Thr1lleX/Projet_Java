package console;

import contrats.Contrat;
import contrats.ContratCommunautaire;
import contrats.ContratFixe;
import contrats.ContratVariable;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Les contrats qu'on peut choisir pour un nouveau membre. */
enum TypeContrat {
    FIXE("Fixe", 0.25),
    /** Moins cher la nuit, plus cher de 18 h à 21 h. */
    VARIABLE("Variable, selon l'heure", 0.25),
    /** Tarif réduit entre membres. */
    COMMUNAUTAIRE("Communautaire, tarif préférentiel", 0.15);

    /** Texte du menu. */
    private final String libelle;
    /** Prix proposé par défaut (€/kWh). */
    private final double prixDefaut;

    TypeContrat(String libelle, double prixDefaut) {
        this.libelle = libelle;
        this.prixDefaut = prixDefaut;
    }

    static TypeContrat demander(Saisie saisie) {
        List<String> lignes = new ArrayList<>();
        for (TypeContrat type : values()) {
            lignes.add(type.libelle);
        }
        int indice = Questions.choisirIndice(saisie, "Contrat :", lignes);
        return values()[indice];
    }

    /**
     * Demande le prix et les dates, puis crée le contrat.
     *
     * @param aujourdhui date simulée, proposée comme début du contrat
     */
    Contrat creer(Saisie saisie, LocalDate aujourdhui) {
        double prix = saisie.lireNombre("Prix du contrat (€/kWh)", 0, 10, prixDefaut);
        LocalDate debut = saisie.lireDate("Début du contrat (AAAA-MM-JJ)", aujourdhui);
        LocalDate fin = saisie.lireDate("Fin du contrat, incluse (AAAA-MM-JJ)", debut.plusYears(1));
        while (fin.isBefore(debut)) {
            saisie.afficher("Erreur : la fin ne peut pas précéder le début.");
            fin = saisie.lireDate("Fin du contrat, incluse (AAAA-MM-JJ)", debut.plusYears(1));
        }

        if (this == FIXE) {
            return new ContratFixe(debut, fin, prix);
        }
        if (this == VARIABLE) {
            return new ContratVariable(debut, fin, prix);
        }
        return new ContratCommunautaire(debut, fin, prix);
    }
}
