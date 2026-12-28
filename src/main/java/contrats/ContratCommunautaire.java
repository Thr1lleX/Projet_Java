package contrats;

import exceptions.ContratInvalideException;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Contrat à tarif préférentiel pour les échanges intra-communauté. */
public class ContratCommunautaire extends Contrat {

    private final double tarifPreferentiel; // €/kWh

    public ContratCommunautaire(LocalDate dateDebut, LocalDate dateFin, double tarifPreferentiel) {
        super(dateDebut, dateFin);
        if (tarifPreferentiel < 0) throw new IllegalArgumentException("Tarif négatif interdit");
        this.tarifPreferentiel = tarifPreferentiel;
    }

    public double getTarifPreferentiel() { return tarifPreferentiel; }

    @Override
    public double calculerFacture(double quantiteKwh, LocalDateTime instant)
            throws ContratInvalideException {
        verifierValidite(instant.toLocalDate());
        verifierQuantite(quantiteKwh);
        return quantiteKwh * tarifPreferentiel;
    }
}
