package contrats;

import exceptions.ContratInvalideException;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Contrat à prix unitaire constant. */
public class ContratFixe extends Contrat {

    private final double prixUnitaireFixe; // €/kWh

    public ContratFixe(LocalDate dateDebut, LocalDate dateFin, double prixUnitaireFixe) {
        super(dateDebut, dateFin);
        if (prixUnitaireFixe < 0) throw new IllegalArgumentException("Prix négatif interdit");
        this.prixUnitaireFixe = prixUnitaireFixe;
    }

    public double getPrixUnitaireFixe() { return prixUnitaireFixe; }

    @Override
    public double calculerFacture(double quantiteKwh, LocalDateTime instant)
            throws ContratInvalideException {
        verifierValidite(instant.toLocalDate());
        verifierQuantite(quantiteKwh);
        return quantiteKwh * prixUnitaireFixe;
    }
}
