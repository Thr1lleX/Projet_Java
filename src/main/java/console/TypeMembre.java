package console;

import contrats.Contrat;
import membres.MembreCommunaute;
import membres.ProsommateurProfessionnel;
import membres.ProsommateurResidentiel;
import reseau.Position;

import java.util.ArrayList;
import java.util.List;

/** Les profils qu'on peut choisir pour un nouveau membre. */
enum TypeMembre {
    RESIDENTIEL("Résidentiel", ProsommateurResidentiel.SEUIL_DECOUVERT),
    /** Entreprise ou copropriété. */
    PROFESSIONNEL("Professionnel", ProsommateurProfessionnel.SEUIL_DECOUVERT);

    /** Texte du menu. */
    private final String libelle;
    /** Solde minimum autorisé (€). */
    private final double seuilDecouvert;

    TypeMembre(String libelle, double seuilDecouvert) {
        this.libelle = libelle;
        this.seuilDecouvert = seuilDecouvert;
    }

    double seuilDecouvert() {
        return seuilDecouvert;
    }

    static TypeMembre demander(Saisie saisie) {
        List<String> lignes = new ArrayList<>();
        for (TypeMembre type : values()) {
            lignes.add(type.libelle);
        }
        int indice = Questions.choisirIndice(saisie, "Profil :", lignes);
        return values()[indice];
    }

    /** Pose la question propre au profil, puis crée le membre. */
    MembreCommunaute creer(Saisie saisie, Position position, Contrat contrat, double solde) {
        if (this == RESIDENTIEL) {
            int occupants = saisie.lireEntier("Nombre d'occupants (1 à 50)", 1, 50);
            return new ProsommateurResidentiel(position, contrat, solde, occupants);
        }
        double volume = saisie.lireNombre("Volume contractuel minimal (kWh)", 0, 1e6, 0);
        return new ProsommateurProfessionnel(position, contrat, solde, volume);
    }
}
