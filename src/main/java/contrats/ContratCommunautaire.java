package contrats;

import exceptions.ContratInvalideException;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Contrat à tarif préférentiel pour les échanges intra-communauté. */
public class ContratCommunautaire extends Contrat {

    /** Tarif préférentiel, en €/kWh. */
    private final double tarifPreferentiel;

    /**
     * Crée un contrat à tarif préférentiel.
     *
     * @param dateDebut         premier jour de validité
     * @param dateFin           dernier jour de validité
     * @param tarifPreferentiel tarif en €/kWh, positif ou nul
     * @throws IllegalArgumentException si le tarif est négatif ou si les dates sont invalides
     */
    public ContratCommunautaire(LocalDate dateDebut, LocalDate dateFin, double tarifPreferentiel) {
        super(dateDebut, dateFin);
        if (tarifPreferentiel < 0) throw new IllegalArgumentException("Tarif négatif interdit");
        this.tarifPreferentiel = tarifPreferentiel;
    }

    /** {@return le tarif préférentiel, en €/kWh} */
    public double getTarifPreferentiel() { return tarifPreferentiel; }

    @Override
    public double calculerFacture(double quantiteKwh, LocalDateTime instant)
            throws ContratInvalideException {
        verifierValidite(instant.toLocalDate());
        verifierQuantite(quantiteKwh);
        return quantiteKwh * tarifPreferentiel;
    }
}
