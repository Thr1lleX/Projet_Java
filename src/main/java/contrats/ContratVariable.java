package contrats;

import exceptions.ContratInvalideException;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Contrat dont le prix dépend de l'heure (pointe / nuit) et d'un indice de marché
 * mis à jour par la simulation.
 */
public class ContratVariable extends Contrat {

    /** Prix de base, avant facteur horaire et indice, en €/kWh. */
    private final double prixBase;
    /** Indice de marché, strictement positif ; 1 est neutre. */
    private double indiceMarche;

    /**
     * Crée un contrat variable, avec un indice de marché neutre.
     *
     * @param dateDebut premier jour de validité
     * @param dateFin   dernier jour de validité
     * @param prixBase  prix de base en €/kWh, positif ou nul
     * @throws IllegalArgumentException si le prix est négatif ou si les dates sont invalides
     */
    public ContratVariable(LocalDate dateDebut, LocalDate dateFin, double prixBase) {
        super(dateDebut, dateFin);
        if (prixBase < 0) throw new IllegalArgumentException("Prix de base négatif interdit");
        this.prixBase = prixBase;
        this.indiceMarche = 1.0;
    }

    /** {@return le prix de base, en €/kWh} */
    public double getPrixBase() { return prixBase; }

    /** {@return l'indice de marché courant} */
    public double getIndiceMarche() { return indiceMarche; }

    /**
     * Modifie l'indice de marché.
     *
     * @param indiceMarche nouvel indice, strictement positif ; 1 est neutre
     * @throws IllegalArgumentException si l'indice n'est pas strictement positif
     */
    public void setIndiceMarche(double indiceMarche) {
        if (indiceMarche <= 0) throw new IllegalArgumentException("Indice de marché > 0 requis");
        this.indiceMarche = indiceMarche;
    }

    /** Facteur horaire : 1,3 de 18 h à 21 h, 0,8 de minuit à 6 h, 1 sinon. */
    private double facteurHoraire(int heure) {
        if (heure >= 18 && heure < 21) return 1.3; // pointe du soir
        if (heure < 6) return 0.8;                 // nuit
        return 1.0;
    }

    @Override
    public double calculerFacture(double quantiteKwh, LocalDateTime instant)
            throws ContratInvalideException {
        verifierValidite(instant.toLocalDate());
        verifierQuantite(quantiteKwh);
        return quantiteKwh * prixBase * facteurHoraire(instant.getHour()) * indiceMarche;
    }
}
