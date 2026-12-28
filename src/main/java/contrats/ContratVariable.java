package contrats;

import exceptions.ContratInvalideException;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Contrat dont le prix dépend de l'heure (pointe / nuit) et d'un indice de marché
 * mis à jour par la simulation.
 */
public class ContratVariable extends Contrat {

    private final double prixBase;  // €/kWh
    private double indiceMarche;    // 1.0 = neutre

    public ContratVariable(LocalDate dateDebut, LocalDate dateFin, double prixBase) {
        super(dateDebut, dateFin);
        if (prixBase < 0) throw new IllegalArgumentException("Prix de base négatif interdit");
        this.prixBase = prixBase;
        this.indiceMarche = 1.0;
    }

    public double getPrixBase() { return prixBase; }
    public double getIndiceMarche() { return indiceMarche; }

    /** @throws IllegalArgumentException si l'indice n'est pas strictement positif */
    public void setIndiceMarche(double indiceMarche) {
        if (indiceMarche <= 0) throw new IllegalArgumentException("Indice de marché > 0 requis");
        this.indiceMarche = indiceMarche;
    }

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
