package contrats;

import exceptions.ContratInvalideException;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Contrat à prix unitaire constant. */
public class ContratFixe extends Contrat {

    /** Prix unitaire, en €/kWh. */
    private final double prixUnitaireFixe;

    /**
     * Crée un contrat à prix constant.
     *
     * @param dateDebut        premier jour de validité
     * @param dateFin          dernier jour de validité
     * @param prixUnitaireFixe prix unitaire en €/kWh, positif ou nul
     * @throws IllegalArgumentException si le prix est négatif ou si les dates sont invalides
     */
    public ContratFixe(LocalDate dateDebut, LocalDate dateFin, double prixUnitaireFixe) {
        super(dateDebut, dateFin);
        if (prixUnitaireFixe < 0) throw new IllegalArgumentException("Prix négatif interdit");
        this.prixUnitaireFixe = prixUnitaireFixe;
    }

    /** {@return le prix unitaire, en €/kWh} */
    public double getPrixUnitaireFixe() { return prixUnitaireFixe; }

    @Override
    public double calculerFacture(double quantiteKwh, LocalDateTime instant)
            throws ContratInvalideException {
        verifierValidite(instant.toLocalDate());
        verifierQuantite(quantiteKwh);
        return quantiteKwh * prixUnitaireFixe;
    }
}
